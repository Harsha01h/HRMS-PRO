package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.shared.exception.ApiException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentStorageService {

    public static final String SCAN_LIMITATION_NOTE = "NOT_SCANNED_NO_AV_ENGINE_CONFIGURED";

    private static final String PDF_MIME = "application/pdf";
    private static final String DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final String XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final String JPEG_MIME = "image/jpeg";
    private static final String PNG_MIME = "image/png";
    private static final String TXT_MIME = "text/plain";

    private static final Map<String, Set<String>> EXT_TO_ALLOWED_MIMES = Map.of(
        "pdf", Set.of(PDF_MIME),
        "docx", Set.of(DOCX_MIME),
        "xlsx", Set.of(XLSX_MIME),
        "jpg", Set.of(JPEG_MIME),
        "jpeg", Set.of(JPEG_MIME),
        "png", Set.of(PNG_MIME)
    );

    private static final Map<String, String> EXT_TO_CANONICAL_TYPE = Map.of(
        "pdf", "PDF",
        "docx", "DOCX",
        "xlsx", "XLSX",
        "jpg", "JPEG",
        "jpeg", "JPEG",
        "png", "PNG"
    );

    private static final int MAX_ZIP_ENTRIES = 1500;
    private static final long MAX_UNCOMPRESSED_ZIP_BYTES = 40L * 1024L * 1024L;
    private static final Set<String> DANGEROUS_ARCHIVE_EXTENSIONS = Set.of(
        ".exe", ".dll", ".bat", ".cmd", ".ps1", ".sh", ".vbs", ".js", ".jar", ".msi", ".html", ".htm", ".svg", ".bin"
    );

    private final DocumentsProperties properties;

    public DocumentStorageService(DocumentsProperties properties) {
        this.properties = properties;
    }

    public StoredDocumentFile store(MultipartFile file, DocumentCategory category) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded document file must not be empty.");
        }

        long effectiveMax = category != null && category.getMaximumFileSize() > 0
            ? Math.min(category.getMaximumFileSize(), properties.getMaxFileSizeBytes())
            : properties.getMaxFileSizeBytes();
        if (file.getSize() > effectiveMax) {
            long mb = Math.max(1L, effectiveMax / (1024L * 1024L));
            throw new ApiException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "File exceeds maximum allowed size (" + mb + " MB / " + effectiveMax + " bytes)."
            );
        }

        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "document";
        String safeOriginalName = sanitizeFilename(rawName);
        String ext = extractExtension(safeOriginalName);
        String canonicalType = EXT_TO_CANONICAL_TYPE.get(ext);
        String contentType = file.getContentType() != null
            ? file.getContentType().toLowerCase(Locale.ROOT).trim()
            : "";

        if (canonicalType == null || !EXT_TO_ALLOWED_MIMES.get(ext).contains(contentType)) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Unsupported file format or MIME type. Only verified PDF, DOCX, XLSX, JPEG, and PNG files are allowed."
            );
        }

        if (category != null) {
            Set<String> categoryAllowed = Arrays.stream(category.getAllowedFileTypes().split(","))
                .map(s -> s.trim().toUpperCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .map(s -> "JPG".equals(s) ? "JPEG" : s)
                .collect(Collectors.toSet());
            if (!categoryAllowed.isEmpty() && !categoryAllowed.contains(canonicalType)) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "File type " + canonicalType + " is not permitted for category '" + category.getName()
                        + "' (allowed: " + category.getAllowedFileTypes() + ")."
                );
            }
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read uploaded document stream.");
        }

        if ((long) bytes.length > effectiveMax) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "File payload exceeds allowed size limit.");
        }

        validateBinarySignature(canonicalType, bytes);
        String checksum = sha256Hex(bytes);

        Path root = resolveVerifiedRootDirectory();
        String storageKey = UUID.randomUUID() + "." + ext;
        Path target = resolveSafeChild(root, storageKey);

        try {
            Files.createDirectories(root);
            Files.write(target, bytes);
            registerRollbackCleanup(storageKey);
        } catch (IOException ex) {
            deleteSilently(storageKey);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to persist uploaded document safely.");
        }

        String canonicalMime = canonicalMimeFor(canonicalType);
        return persistBytes(safeOriginalName, canonicalMime, bytes);
    }

    public StoredDocumentFile storeHelpdeskAttachment(MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded attachment file must not be empty.");
        }
        long effectiveMax = maxBytes > 0 ? Math.min(maxBytes, properties.getMaxFileSizeBytes()) : properties.getMaxFileSizeBytes();
        if (file.getSize() > effectiveMax) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Attachment exceeds maximum allowed size (" + (effectiveMax / (1024L * 1024L)) + " MB).");
        }
        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "attachment";
        String safeOriginalName = sanitizeFilename(rawName);
        String ext = extractExtension(safeOriginalName);
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT).trim() : "";

        if ("txt".equals(ext)) {
            if (!TXT_MIME.equals(contentType) && !contentType.startsWith("text/plain;")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid MIME type for TXT attachment.");
            }
            byte[] bytes;
            try {
                bytes = file.getBytes();
            } catch (IOException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read uploaded TXT attachment.");
            }
            if ((long) bytes.length > effectiveMax) {
                throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Attachment payload exceeds allowed limit.");
            }
            validatePlainTextSafe(bytes);
            return persistBytes(safeOriginalName, TXT_MIME, bytes);
        }

        return store(file, null);
    }

    private void validatePlainTextSafe(byte[] bytes) {
        for (byte b : bytes) {
            int unsigned = b & 0xFF;
            if (unsigned == 0x00 || (unsigned < 0x09) || (unsigned > 0x0D && unsigned < 0x20)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Binary or control characters rejected inside TXT attachment.");
            }
        }
        String text = new String(bytes, java.nio.charset.StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        if (text.contains("<script") || text.contains("<html") || text.contains("<svg") || text.contains("javascript:")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsafe HTML/script content detected inside TXT attachment.");
        }
    }

    public StoredDocumentFile storeBytes(String originalName, String contentType, byte[] bytes) {
        String safeOriginalName = sanitizeFilename(originalName != null ? originalName : "document.pdf");
        String ext = extractExtension(safeOriginalName);
        String canonicalType = EXT_TO_CANONICAL_TYPE.get(ext);
        if (canonicalType == null || !EXT_TO_ALLOWED_MIMES.getOrDefault(ext, Set.of()).contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid generated document file type.");
        }
        validateBinarySignature(canonicalType, bytes);
        return persistBytes(safeOriginalName, contentType, bytes);
    }

    private StoredDocumentFile persistBytes(String safeOriginalName, String canonicalMime, byte[] bytes) {
        String ext = extractExtension(safeOriginalName);
        String checksum = sha256Hex(bytes);
        Path root = resolveVerifiedRootDirectory();
        String storageKey = UUID.randomUUID() + "." + ext;
        Path target = resolveSafeChild(root, storageKey);

        try {
            Files.createDirectories(root);
            Files.write(target, bytes);
            registerRollbackCleanup(storageKey);
        } catch (IOException ex) {
            deleteSilently(storageKey);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to persist uploaded document safely.");
        }

        return new StoredDocumentFile(
            safeOriginalName,
            storageKey,
            canonicalMime,
            bytes.length,
            checksum,
            SCAN_LIMITATION_NOTE
        );
    }

    public Resource loadAsResource(String storageKey) {
        Path target = resolveExistingPath(storageKey);
        return new FileSystemResource(target);
    }

    public byte[] loadBytes(String storageKey) {
        Path target = resolveExistingPath(storageKey);
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read stored document file.");
        }
    }

    public void deleteSilently(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Path root = resolveVerifiedRootDirectory();
            Path target = resolveSafeChild(root, storageKey);
            Files.deleteIfExists(target);
        } catch (Exception ignored) {
        }
    }

    private Path resolveExistingPath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Document file reference is missing.");
        }
        Path root = resolveVerifiedRootDirectory();
        Path target = resolveSafeChild(root, storageKey);
        if (!Files.exists(target) || !Files.isRegularFile(target) || Files.isSymbolicLink(target)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Stored document file could not be found.");
        }
        return target;
    }

    private Path resolveVerifiedRootDirectory() {
        try {
            Path configured = Paths.get(properties.getStorageDir()).toAbsolutePath().normalize();
            if (Files.isSymbolicLink(configured)) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Storage root symlink is not permitted.");
            }
            if (Files.exists(configured)) {
                Path real = configured.toRealPath();
                if (!real.equals(configured)) {
                    throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Storage root real-path mismatch.");
                }
            }
            return configured;
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to resolve document storage root.");
        }
    }

    private Path resolveSafeChild(Path root, String storageKey) {
        if (storageKey.contains("..")
            || storageKey.contains("/")
            || storageKey.contains("\\")
            || storageKey.indexOf('\0') >= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid storage key.");
        }
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Path traversal attempt rejected.");
        }
        if (Files.isSymbolicLink(resolved)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Symbolic link target rejected.");
        }
        return resolved;
    }

    private void registerRollbackCleanup(String storageKey) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        deleteSilently(storageKey);
                    }
                }
            });
        }
    }

    private void validateBinarySignature(String canonicalType, byte[] bytes) {
        switch (canonicalType) {
            case "PDF" -> {
                if (!(bytes.length >= 5
                    && bytes[0] == '%'
                    && bytes[1] == 'P'
                    && bytes[2] == 'D'
                    && bytes[3] == 'F'
                    && bytes[4] == '-')) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid PDF file signature or MIME mismatch.");
                }
            }
            case "JPEG" -> {
                if (!(bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid JPEG file signature or MIME mismatch.");
                }
            }
            case "PNG" -> {
                byte[] sig = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
                if (bytes.length < sig.length) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid PNG file signature.");
                }
                for (int i = 0; i < sig.length; i++) {
                    if (bytes[i] != sig[i]) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid PNG file signature or MIME mismatch.");
                    }
                }
            }
            case "DOCX" -> validateOoxmlArchive(bytes, "word/document.xml", "DOCX");
            case "XLSX" -> validateOoxmlArchive(bytes, "xl/workbook.xml", "XLSX");
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type.");
        }
    }

    private void validateOoxmlArchive(byte[] bytes, String requiredMainPart, String formatLabel) {
        if (bytes.length < 4
            || bytes[0] != 0x50
            || bytes[1] != 0x4B
            || bytes[2] != 0x03
            || bytes[3] != 0x04) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid " + formatLabel + " container signature.");
        }

        boolean hasContentTypes = false;
        boolean hasMainPart = false;
        int entryCount = 0;
        long totalUncompressed = 0L;
        byte[] buffer = new byte[4096];

        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entryCount++;
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, formatLabel + " archive exceeds safe entry count limit.");
                }

                String name = entry.getName();
                if (name == null || name.contains("..") || name.startsWith("/") || name.startsWith("\\")) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Unsafe path entry inside " + formatLabel + " archive.");
                }
                String lower = name.toLowerCase(Locale.ROOT);
                for (String badExt : DANGEROUS_ARCHIVE_EXTENSIONS) {
                    if (lower.endsWith(badExt) || lower.contains("vbaproject")) {
                        throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "Disallowed active or executable content detected inside " + formatLabel + " archive."
                        );
                    }
                }

                int read;
                while ((read = zis.read(buffer)) != -1) {
                    totalUncompressed += read;
                    if (totalUncompressed > MAX_UNCOMPRESSED_ZIP_BYTES) {
                        throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            formatLabel + " archive exceeds safe uncompressed size limit."
                        );
                    }
                }

                if ("[Content_Types].xml".equals(name)) {
                    hasContentTypes = true;
                } else if (requiredMainPart.equals(name)) {
                    hasMainPart = true;
                }
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Malformed " + formatLabel + " archive structure.");
        }

        if (!hasContentTypes || !hasMainPart) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Invalid " + formatLabel + " archive structure: missing required Office XML parts."
            );
        }
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SHA-256 checksum provider unavailable.");
        }
    }

    private String sanitizeFilename(String raw) {
        String base = Paths.get(raw).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        if (base.startsWith(".")) {
            base = "doc_" + base;
        }
        return base.length() > 180 ? base.substring(base.length() - 180) : base;
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx <= 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private String canonicalMimeFor(String canonicalType) {
        return switch (canonicalType) {
            case "PDF" -> PDF_MIME;
            case "DOCX" -> DOCX_MIME;
            case "XLSX" -> XLSX_MIME;
            case "JPEG" -> JPEG_MIME;
            case "PNG" -> PNG_MIME;
            default -> "application/octet-stream";
        };
    }

    public record StoredDocumentFile(
        String originalFileName,
        String internalStorageKey,
        String contentType,
        long fileSize,
        String checksum,
        String scanNote
    ) {
    }
}
