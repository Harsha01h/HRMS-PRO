package com.hrmspro.modules.recruitment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.service.RecruitmentPipelineValidator;
import com.hrmspro.modules.recruitment.service.ResumeStorageService;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.shared.exception.ApiException;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

class ResumeStorageServiceAndValidatorTest {

    @TempDir
    Path tempDir;

    @Test
    void validatesPdfAndDocxMagicSignaturesAndRejectsInvalidOrOversizedFiles() throws Exception {
        RecruitmentProperties props = new RecruitmentProperties();
        props.setResumeStorageDir(tempDir.toString());
        props.setMaxResumeSizeBytes(1024L); // 1 KB for quick oversized test
        ResumeStorageService service = new ResumeStorageService(props);

        // Valid PDF
        MockMultipartFile validPdf = new MockMultipartFile(
            "file", "cv.pdf", "application/pdf", "%PDF-1.7\nSample PDF Resume".getBytes(StandardCharsets.US_ASCII)
        );
        ResumeStorageService.StoredResume storedPdf = service.storeResume(validPdf);
        assertThat(storedPdf.storageKey()).endsWith(".pdf");
        assertThat(service.loadResumeBytes(storedPdf.storageKey())).startsWith("%PDF-".getBytes(StandardCharsets.US_ASCII));

        // Valid DOCX archive
        ByteArrayOutputStream docxOut = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(docxOut)) {
            zos.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zos.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("word/document.xml"));
            zos.write("<w:document/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        MockMultipartFile validDocx = new MockMultipartFile(
            "file",
            "resume.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            docxOut.toByteArray()
        );
        ResumeStorageService.StoredResume storedDocx = service.storeResume(validDocx);
        assertThat(storedDocx.storageKey()).endsWith(".docx");

        // Spoofed executable disguised as .pdf (MZ header) -> rejected
        MockMultipartFile spoofedExe = new MockMultipartFile(
            "file", "malware.pdf", "application/pdf", "MZ\u0090\u0000FakeExecutable".getBytes(StandardCharsets.ISO_8859_1)
        );
        assertThatThrownBy(() -> service.storeResume(spoofedExe))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Invalid PDF signature");

        // Unsupported executable MIME/extension -> rejected
        MockMultipartFile scriptFile = new MockMultipartFile(
            "file", "run.sh", "text/x-shellscript", "#!/bin/sh\necho hi".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> service.storeResume(scriptFile))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Only valid PDF and DOCX");

        // Oversized file -> rejected with 413
        MockMultipartFile huge = new MockMultipartFile(
            "file", "big.pdf", "application/pdf", new byte[2048]
        );
        assertThatThrownBy(() -> service.storeResume(huge))
            .isInstanceOf(ApiException.class)
            .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE));

        // Path traversal on read -> rejected
        assertThatThrownBy(() -> service.loadResumeBytes("../secret.pdf"))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Invalid storage key");
    }

    @Test
    void enforcesValidAndInvalidStageTransitionsAndRejectionAuditRules() {
        RecruitmentPipelineValidator validator = new RecruitmentPipelineValidator();

        validator.validateManualTransition(RecruitmentStage.APPLIED, RecruitmentStage.SCREENING, "ok", Role.HR_ADMIN);
        validator.validateManualTransition(RecruitmentStage.INTERVIEW_IN_PROGRESS, RecruitmentStage.SELECTED, "panel ok", Role.SENIOR_MANAGER);

        // Cannot jump directly to HIRED
        assertThatThrownBy(() ->
            validator.validateManualTransition(RecruitmentStage.SELECTED, RecruitmentStage.HIRED, "hire", Role.SUPER_ADMIN)
        ).isInstanceOf(ApiException.class).hasMessageContaining("HIRED");

        // Cannot reject without reason
        assertThatThrownBy(() ->
            validator.validateManualTransition(RecruitmentStage.SCREENING, RecruitmentStage.REJECTED, "  ", Role.HR_ADMIN)
        ).isInstanceOf(ApiException.class).hasMessageContaining("rejection reason");

        // Cannot reopen REJECTED as SENIOR_MANAGER or without reason
        assertThatThrownBy(() ->
            validator.validateManualTransition(RecruitmentStage.REJECTED, RecruitmentStage.SCREENING, "retry", Role.SENIOR_MANAGER)
        ).isInstanceOf(ApiException.class).satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() ->
            validator.validateManualTransition(RecruitmentStage.REJECTED, RecruitmentStage.SCREENING, "", Role.HR_ADMIN)
        ).isInstanceOf(ApiException.class).hasMessageContaining("audit reason");

        validator.validateManualTransition(RecruitmentStage.REJECTED, RecruitmentStage.SCREENING, "Reconsidered by hiring panel", Role.HR_ADMIN);
    }
}
