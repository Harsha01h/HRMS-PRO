package com.hrmspro.modules.recruitment.service;

import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.shared.exception.ApiException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResumeStorageService {

    private static final String PDF_MIME = "application/pdf";
    private static final String DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(PDF_MIME, DOCX_MIME);
    public static final String SCAN_LIMITATION_NOTE = "NOT_SCANNED_NO_AV_ENGINE_CONFIGURED";

    private final RecruitmentProperties properties;

    public ResumeStorageService(RecruitmentProperties properties) {
        this.properties = properties;
    }

    public StoredResume storeResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resume file must not be empty.");
        }
        if (file.getSize() > properties.getMaxResumeSizeBytes()) {
            throw new ApiException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "Resume file exceeds maximum allowed size of " + (properties.getMaxResumeSizeBytes() / (1024 * 1024)) + " MB."
            );
        }

        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "resume";
        String safeOriginalName = sanitizeFilename(rawName);
        String ext = extractExtension(safeOriginalName);
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";

        if (!ALLOWED_MIME_TYPES.contains(contentType) || (!"pdf".equals(ext) && !"docx".equals(ext))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only valid PDF and DOCX resume files are accepted.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read uploaded resume file.");
        }

        if ("pdf".equals(ext)) {
            if (!PDF_MIME.equals(contentType) || !hasPdfSignature(bytes)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid PDF signature or MIME mismatch.");
            }
        } else {
            if (!DOCX_MIME.equals(contentType) || !hasDocxSignature(bytes)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid DOCX archive signature or MIME mismatch.");
            }
        }

        Path root = resolveRootDirectory();
        String storageKey = UUID.randomUUID() + "." + ext;
        Path target = resolveSafeChild(root, storageKey);

        try {
            Files.createDirectories(root);
            Files.write(target, bytes);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to persist uploaded resume safely.");
        }

        return new StoredResume(safeOriginalName, storageKey, contentType, bytes.length, SCAN_LIMITATION_NOTE);
    }

    public byte[] loadResumeBytes(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Candidate resume not found.");
        }
        Path root = resolveRootDirectory();
        Path target = resolveSafeChild(root, storageKey);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Stored resume file could not be found.");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read stored resume file.");
        }
    }

    public void deleteSilently(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Path root = resolveRootDirectory();
            Path target = resolveSafeChild(root, storageKey);
            Files.deleteIfExists(target);
        } catch (Exception ignored) {
        }
    }

    private Path resolveRootDirectory() {
        return Paths.get(properties.getResumeStorageDir()).toAbsolutePath().normalize();
    }

    private Path resolveSafeChild(Path root, String storageKey) {
        if (storageKey.contains("..") || storageKey.contains("/") || storageKey.contains("\\")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid storage key.");
        }
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid storage path traversal attempt.");
        }
        return resolved;
    }

    private boolean hasPdfSignature(byte[] bytes) {
        return bytes.length >= 5
            && bytes[0] == '%'
            && bytes[1] == 'P'
            && bytes[2] == 'D'
            && bytes[3] == 'F'
            && bytes[4] == '-';
    }

    private boolean hasDocxSignature(byte[] bytes) {
        if (bytes.length < 4
            || bytes[0] != 0x50
            || bytes[1] != 0x4B
            || bytes[2] != 0x03
            || bytes[3] != 0x04) {
            return false;
        }
        boolean hasContentTypes = false;
        boolean hasWordDoc = false;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            int entriesChecked = 0;
            while ((entry = zis.getNextEntry()) != null && entriesChecked < 200) {
                entriesChecked++;
                String name = entry.getName();
                if ("[Content_Types].xml".equals(name)) {
                    hasContentTypes = true;
                } else if ("word/document.xml".equals(name)) {
                    hasWordDoc = true;
                }
                if (hasContentTypes && hasWordDoc) {
                    return true;
                }
            }
        } catch (IOException ex) {
            return false;
        }
        return false;
    }

    private String sanitizeFilename(String raw) {
        String nameOnly = Paths.get(raw).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        return nameOnly.length() > 180 ? nameOnly.substring(nameOnly.length() - 180) : nameOnly;
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx <= 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    public record StoredResume(
        String originalFilename,
        String storageKey,
        String contentType,
        long sizeBytes,
        String scanNote
    ) {
    }
}
