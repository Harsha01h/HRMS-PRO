package com.hrmspro.modules.documents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.service.DocumentStorageService;
import com.hrmspro.shared.exception.ApiException;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class DocumentStorageServiceUnitTest {

    @TempDir
    Path tempDir;

    @Test
    void storesValidPdfImageDocxXlsxWithSha256AndUniqueKeys() throws Exception {
        DocumentsProperties props = new DocumentsProperties();
        props.setStorageDir(tempDir.toString());
        props.setMaxFileSizeBytes(10L * 1024L * 1024L);
        DocumentStorageService storage = new DocumentStorageService(props);

        DocumentCategory cat = buildCategory("PDF,DOCX,XLSX,JPEG,PNG", 5L * 1024L * 1024L);

        // PDF + collision prevention (same original filename twice)
        MockMultipartFile pdf1 = new MockMultipartFile(
            "file", "contract.pdf", "application/pdf", "%PDF-1.7\nFirst".getBytes(StandardCharsets.US_ASCII)
        );
        MockMultipartFile pdf2 = new MockMultipartFile(
            "file", "contract.pdf", "application/pdf", "%PDF-1.7\nSecond".getBytes(StandardCharsets.US_ASCII)
        );
        var stored1 = storage.store(pdf1, cat);
        var stored2 = storage.store(pdf2, cat);

        assertThat(stored1.internalStorageKey()).isNotEqualTo(stored2.internalStorageKey());
        assertThat(stored1.checksum()).hasSize(64).isNotEqualTo(stored2.checksum());
        assertThat(stored1.scanNote()).isEqualTo(DocumentStorageService.SCAN_LIMITATION_NOTE);
        assertThat(storage.loadBytes(stored1.internalStorageKey())).containsExactly("%PDF-1.7\nFirst".getBytes(StandardCharsets.US_ASCII));

        // PNG + JPEG
        byte[] pngBytes = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01};
        MockMultipartFile png = new MockMultipartFile("file", "photo.png", "image/png", pngBytes);
        assertThat(storage.store(png, cat).internalStorageKey()).endsWith(".png");

        byte[] jpgBytes = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile jpg = new MockMultipartFile("file", "scan.jpg", "image/jpeg", jpgBytes);
        assertThat(storage.store(jpg, cat).internalStorageKey()).endsWith(".jpg");

        // DOCX & XLSX
        MockMultipartFile docx = new MockMultipartFile(
            "file",
            "policy.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            createZipBytes("[Content_Types].xml", "word/document.xml")
        );
        assertThat(storage.store(docx, cat).internalStorageKey()).endsWith(".docx");

        MockMultipartFile xlsx = new MockMultipartFile(
            "file",
            "sheet.xlsx",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            createZipBytes("[Content_Types].xml", "xl/workbook.xml")
        );
        assertThat(storage.store(xlsx, cat).internalStorageKey()).endsWith(".xlsx");
    }

    @Test
    void rejectsSpoofedOversizedDangerousArchivesAndPathTraversalAndCleansUpRollback() throws Exception {
        DocumentsProperties props = new DocumentsProperties();
        props.setStorageDir(tempDir.toString());
        props.setMaxFileSizeBytes(2048L);
        DocumentStorageService storage = new DocumentStorageService(props);

        DocumentCategory cat = buildCategory("PDF,DOCX", 2048L);

        // Executable disguised as PDF
        MockMultipartFile fakePdf = new MockMultipartFile(
            "file", "payload.pdf", "application/pdf", "MZ\u0090fake".getBytes(StandardCharsets.ISO_8859_1)
        );
        assertThatThrownBy(() -> storage.store(fakePdf, cat))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Invalid PDF");

        // Unsupported HTML / SVG
        MockMultipartFile html = new MockMultipartFile(
            "file", "xss.html", "text/html", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> storage.store(html, cat))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Unsupported file format");

        // Disallowed macro / executable inside DOCX archive
        MockMultipartFile badDocx = new MockMultipartFile(
            "file",
            "macro.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            createZipBytes("[Content_Types].xml", "word/document.xml", "word/vbaProject.bin")
        );
        assertThatThrownBy(() -> storage.store(badDocx, cat))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Disallowed active or executable content");

        // Zip-slip entry inside DOCX
        MockMultipartFile zipSlip = new MockMultipartFile(
            "file",
            "slip.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            createZipBytes("[Content_Types].xml", "../escape.txt")
        );
        assertThatThrownBy(() -> storage.store(zipSlip, cat))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Unsafe path entry");

        // Oversized -> 413
        MockMultipartFile big = new MockMultipartFile("file", "huge.pdf", "application/pdf", new byte[4096]);
        assertThatThrownBy(() -> storage.store(big, cat))
            .isInstanceOf(ApiException.class)
            .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE));

        // Path traversal on read -> rejected
        assertThatThrownBy(() -> storage.loadBytes("../etc/passwd"))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Invalid storage key");

        // Rollback synchronization cleanup
        TransactionSynchronizationManager.initSynchronization();
        try {
            MockMultipartFile rollbackPdf = new MockMultipartFile(
                "file", "tx.pdf", "application/pdf", "%PDF-1.4\ntx".getBytes(StandardCharsets.US_ASCII)
            );
            var stored = storage.store(rollbackPdf, cat);
            Path storedPath = tempDir.resolve(stored.internalStorageKey());
            assertThat(Files.exists(storedPath)).isTrue();
            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }
            assertThat(Files.exists(storedPath)).isFalse();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private DocumentCategory buildCategory(String allowedTypes, long maxBytes) {
        DocumentCategory cat = new DocumentCategory();
        cat.setName("Test Cat");
        cat.setCode("TEST_CAT");
        cat.setCategoryType(CategoryType.EMPLOYEE);
        cat.setAllowedFileTypes(allowedTypes);
        cat.setMaximumFileSize(maxBytes);
        return cat;
    }

    private byte[] createZipBytes(String... entries) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(out)) {
            for (String entry : entries) {
                zos.putNextEntry(new ZipEntry(entry));
                zos.write("<xml/>".getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
        }
        return out.toByteArray();
    }
}
