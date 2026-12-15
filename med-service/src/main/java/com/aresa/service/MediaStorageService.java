package com.aresa.service;

import com.aresa.entity.FileObject;
import com.aresa.entity.FileObjectStatus;
import com.aresa.entity.ObjectVersion;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.FileObjectRepository;
import com.aresa.repository.ObjectVersionRepository;
import com.aresa.storage.BlobStoragePort;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class MediaStorageService {

    private static final int MAX_DOCX_UNZIPPED_BYTES = 32 * 1024 * 1024;
    private static final UUID ANONYMOUS_SYSTEM_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    public static final Set<String> PUBLIC_PURPOSES = Set.of(
            "PROFILE_PHOTO", "PROFILE_COVER", "COMPANY_LOGO", "COMPANY_COVER", "POST_IMAGE", "FEATURED");
    private static final Set<String> IMAGE_PURPOSES = Set.of(
            "PROFILE_PHOTO", "PROFILE_COVER", "COMPANY_LOGO", "COMPANY_COVER", "POST_IMAGE");
    private static final Map<String, Long> PURPOSE_LIMITS = Map.ofEntries(
            Map.entry("CV", 5_000_000L),
            Map.entry("INTERVIEW_LETTER", 5_000_000L),
            Map.entry("VERIFICATION_DOC", 10_000_000L),
            Map.entry("CHATBOT_DOC", 10_000_000L),
            Map.entry("COMPANY_LOGO", 2_000_000L),
            Map.entry("COMPANY_COVER", 8_000_000L),
            Map.entry("PROFILE_PHOTO", 8_000_000L),
            Map.entry("PROFILE_COVER", 8_000_000L),
            Map.entry("POST_IMAGE", 8_000_000L),
            Map.entry("FEATURED", 100_000_000L)
    );

    private final FileObjectRepository fileObjectRepository;
    private final ObjectVersionRepository objectVersionRepository;
    private final BlobStoragePort storagePort;

    public String storageProvider() {
        return storagePort.providerName();
    }

    @Transactional
    public StoredMedia storeFile(
            UUID uploaderId,
            String rawPurpose,
            String rawOwnerService,
            String rawFileName,
            byte[] bytes) {

        String purpose = normalizePurpose(rawPurpose);
        Long maxSize = PURPOSE_LIMITS.get(purpose);
        if (maxSize == null) {
            throw new BadRequestException("purpose không hợp lệ: " + rawPurpose);
        }
        if (bytes == null || bytes.length == 0) {
            throw new BadRequestException("Tệp tải lên đang trống.");
        }
        if (bytes.length > maxSize) {
            throw new BadRequestException("Dung lượng tệp vượt giới hạn cho phép (" + maxSize + " byte).");
        }

        String contentType = detectAndValidateMime(purpose, bytes);
        String ownerService = StringUtils.hasText(rawOwnerService) ? rawOwnerService.trim().toUpperCase() : "APP";
        String cleanName = sanitizeFileName(rawFileName, defaultExtensionFor(contentType));
        String sha256 = sha256Hex(bytes);

        FileObject file = new FileObject();
        file.setUploaderId(uploaderId != null ? uploaderId : ANONYMOUS_SYSTEM_ID);
        file.setPurpose(purpose);
        file.setOwnerService(ownerService.length() > 32 ? ownerService.substring(0, 32) : ownerService);
        file.setClaimedSizeBytes((long) bytes.length);
        file.setStatus(FileObjectStatus.UPLOADING);
        file.setDetectedMime(contentType);
        file.setFileName(cleanName);
        file = fileObjectRepository.save(file);

        return persistVersionAndMarkReady(file, bytes, contentType, sha256);
    }

    @Transactional
    public StoredMedia storeForUploadSession(UUID uploadId, UUID requesterId, String rawFileName, byte[] bytes) {
        FileObject file = fileObjectRepository.findById(uploadId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên upload: " + uploadId));
        if (!ANONYMOUS_SYSTEM_ID.equals(file.getUploaderId()) && requesterId != null
                && !file.getUploaderId().equals(requesterId)) {
            throw new ForbiddenException("Bạn không có quyền ghi vào phiên upload này.");
        }
        String purpose = normalizePurpose(file.getPurpose());
        Long maxSize = PURPOSE_LIMITS.get(purpose);
        if (bytes == null || bytes.length == 0) {
            throw new BadRequestException("Tệp tải lên đang trống.");
        }
        if (maxSize != null && bytes.length > maxSize) {
            throw new BadRequestException("Dung lượng tệp vượt giới hạn cho phép (" + maxSize + " byte).");
        }

        String contentType = detectAndValidateMime(purpose, bytes);
        file.setClaimedSizeBytes((long) bytes.length);
        file.setDetectedMime(contentType);
        file.setFileName(sanitizeFileName(rawFileName, defaultExtensionFor(contentType)));
        return persistVersionAndMarkReady(file, bytes, contentType, sha256Hex(bytes));
    }

    @Transactional(readOnly = true)
    public LoadedMedia loadPublic(UUID fileId) {
        FileObject file = findReadyFile(fileId);
        if (!PUBLIC_PURPOSES.contains(file.getPurpose())) {
            throw new ForbiddenException("Tệp này không thuộc nhóm truy cập công khai.");
        }
        return loadVersionBytes(file);
    }

    @Transactional(readOnly = true)
    public LoadedMedia loadPrivateOrAuthorized(UUID fileId, UUID requesterId, boolean admin) {
        FileObject file = findReadyFile(fileId);
        boolean ownerMatch = requesterId != null && file.getUploaderId().equals(requesterId);
        if (!PUBLIC_PURPOSES.contains(file.getPurpose()) && !admin && !ownerMatch) {
            throw new ForbiddenException("Bạn không có quyền tải tệp này.");
        }
        return loadVersionBytes(file);
    }

    @Transactional(readOnly = true)
    public LoadedMedia loadInternal(UUID fileId) {
        FileObject file = findReadyFile(fileId);
        return loadVersionBytes(file);
    }

    private StoredMedia persistVersionAndMarkReady(
            FileObject file, byte[] bytes, String contentType, String sha256) {
        int nextVersionNo = objectVersionRepository
                .findByFileObject_IdOrderByVersionNoDesc(file.getId()).size() + 1;
        String blobKey = file.getPurpose() + "/" + file.getOwnerService() + "/" + file.getId() + "/v" + nextVersionNo;

        storagePort.put(blobKey, bytes, contentType);

        ObjectVersion version = new ObjectVersion();
        version.setFileObject(file);
        version.setVersionNo(nextVersionNo);
        version.setBlobKey(blobKey);
        version.setChecksumSha256(sha256);
        version.setSizeBytes((long) bytes.length);
        version.setContentType(contentType);
        version = objectVersionRepository.save(version);

        file.setCurrentVersionId(version.getId());
        file.setStatus(FileObjectStatus.READY);
        file.setDetectedMime(contentType);
        file = fileObjectRepository.save(file);

        String publicUrl = PUBLIC_PURPOSES.contains(file.getPurpose())
                ? "/svc/med/api/v1/med/public/" + file.getId()
                : null;
        return new StoredMedia(
                file.getId(),
                version.getId(),
                file.getFileName(),
                file.getPurpose(),
                contentType,
                version.getSizeBytes(),
                sha256,
                storagePort.providerName(),
                publicUrl);
    }

    private FileObject findReadyFile(UUID fileId) {
        FileObject file = fileObjectRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy file: " + fileId));
        if (file.getStatus() != FileObjectStatus.READY || file.getCurrentVersionId() == null) {
            throw new ResourceNotFoundException("Tệp chưa sẵn sàng để tải xuống: " + fileId);
        }
        return file;
    }

    private LoadedMedia loadVersionBytes(FileObject file) {
        ObjectVersion version = objectVersionRepository.findById(file.getCurrentVersionId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên bản tệp: " + file.getId()));
        byte[] bytes = storagePort.get(version.getBlobKey());
        String name = StringUtils.hasText(file.getFileName())
                ? file.getFileName()
                : file.getId() + defaultExtensionFor(version.getContentType());
        return new LoadedMedia(file.getId(), name, version.getContentType(), bytes);
    }

    private static String normalizePurpose(String rawPurpose) {
        return rawPurpose == null ? "" : rawPurpose.trim().toUpperCase();
    }

    private static String detectAndValidateMime(String purpose, byte[] bytes) {
        String detected = detectSignature(bytes);
        if (detected == null) {
            throw new BadRequestException("Định dạng tệp không được hỗ trợ hoặc tệp bị hỏng.");
        }
        if (IMAGE_PURPOSES.contains(purpose) && !detected.startsWith("image/")) {
            throw new BadRequestException("Mục đích " + purpose + " chỉ chấp nhận ảnh PNG, JPEG, WEBP hoặc GIF.");
        }
        if (("CV".equals(purpose) || "INTERVIEW_LETTER".equals(purpose))
                && !("application/pdf".equals(detected)
                        || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(detected))) {
            throw new BadRequestException("CV hoặc thư phỏng vấn phải là định dạng PDF hoặc DOCX.");
        }
        if ("VERIFICATION_DOC".equals(purpose)
                && !("application/pdf".equals(detected)
                        || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(detected)
                        || "image/png".equals(detected)
                        || "image/jpeg".equals(detected)
                        || "image/webp".equals(detected))) {
            throw new BadRequestException("Tài liệu xác minh chỉ chấp nhận PDF, DOCX hoặc ảnh PNG/JPEG/WEBP.");
        }
        return detected;
    }

    private static String detectSignature(byte[] b) {
        if (b.length >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-') {
            return "application/pdf";
        }
        if (b.length >= 8
                && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == '\r' && b[5] == '\n' && b[6] == 0x1A && b[7] == '\n') {
            return "image/png";
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        if (b.length >= 6) {
            String header = new String(b, 0, 6, StandardCharsets.US_ASCII);
            if ("GIF87a".equals(header) || "GIF89a".equals(header)) {
                return "image/gif";
            }
        }
        if (isValidDocxZip(b)) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
        return null;
    }

    private static boolean isValidDocxZip(byte[] bytes) {
        if (bytes.length < 4 || bytes[0] != 'P' || bytes[1] != 'K' || bytes[2] != 0x03 || bytes[3] != 0x04) {
            return false;
        }
        boolean hasTypes = false;
        boolean hasDoc = false;
        int totalUnzipped = 0;
        byte[] buf = new byte[4096];
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if ("[Content_Types].xml".equals(entry.getName())) {
                    hasTypes = true;
                }
                if ("word/document.xml".equals(entry.getName())) {
                    hasDoc = true;
                }
                int read;
                while ((read = zip.read(buf)) > 0) {
                    totalUnzipped += read;
                    if (totalUnzipped > MAX_DOCX_UNZIPPED_BYTES) {
                        throw new BadRequestException("Tệp DOCX vượt kích thước giải nén an toàn.");
                    }
                }
            }
        } catch (IOException ex) {
            return false;
        }
        return hasTypes && hasDoc;
    }

    private static String sanitizeFileName(String raw, String fallbackExt) {
        if (!StringUtils.hasText(raw)) {
            return "file" + fallbackExt;
        }
        String normalized = raw.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        base = base.replaceAll("[\\p{Cntrl}\"]", "_").trim();
        if (base.isEmpty()) {
            return "file" + fallbackExt;
        }
        return base.length() > 200 ? base.substring(0, 200) : base;
    }

    private static String defaultExtensionFor(String mime) {
        return switch (mime) {
            case "application/pdf" -> ".pdf";
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> ".docx";
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".bin";
        };
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record StoredMedia(
            UUID fileId,
            UUID versionId,
            String fileName,
            String purpose,
            String contentType,
            long sizeBytes,
            String sha256,
            String storageProvider,
            String publicUrl) {}

    public record LoadedMedia(UUID fileId, String fileName, String contentType, byte[] bytes) {}
}
