package com.aresa.core.application;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.JobSeekingRequest;
import com.aresa.dto.ProfileDto;
import com.aresa.dto.UpdateProfileRequest;
import com.aresa.dto.VisibilityRequest;
import com.aresa.core.model.FieldVisibility;
import com.aresa.core.model.JobSeekingPreference;
import com.aresa.core.model.Profile;
import com.aresa.core.model.ProfileChangePreference;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.core.port.out.FieldVisibilityStore;
import com.aresa.core.port.out.JobSeekingPreferenceStore;
import com.aresa.core.port.out.ProfileChangePreferenceStore;
import com.aresa.core.port.out.ProfileStore;

import com.aresa.core.port.in.ProfileUseCase;

import lombok.RequiredArgsConstructor;

/**
 * Nghiệp vụ hồ sơ PRO: đọc có lọc quyền, cập nhật version, visibility, job-seeking.
 * Mọi quyết định đọc dùng owner state hiện hành, không tin cache/index cũ (arc42 §8.2).
 */
@Service
@RequiredArgsConstructor
public class ProfileService implements ProfileUseCase {

    private final ProfileStore profiles;
    private final FieldVisibilityStore visibilities;
    private final JobSeekingPreferenceStore jobSeeking;
    private final ProfileChangePreferenceStore changePrefs;

    /** Xem hồ sơ nghề nghiệp, lọc từng trường theo visibility của chủ hồ sơ (SFS-PRO-PRO-01). */
    @Transactional(readOnly = true)
    @Override
    public ProfileDto viewProfile(UUID targetId, UUID viewerId, boolean isConnection) {
        Profile p = profiles.findById(targetId)
                .filter(Profile::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Ho so khong kha dung"));
        Map<String, String> vis = loadVisibility(targetId);
        boolean self = viewerId != null && viewerId.equals(targetId);
        ProfileDto dto = new ProfileDto();
        dto.setAccountId(p.getAccountId());
        dto.setDisplayName(p.getDisplayName());
        dto.setHeadline(allowed(vis, "headline", self, isConnection) ? p.getHeadline() : null);
        dto.setLocation(allowed(vis, "location", self, isConnection) ? p.getLocation() : null);
        dto.setAbout(allowed(vis, "about", self, isConnection) ? p.getAbout() : null);
        if (self) dto.setVersion(p.getVersion());
        // Contact chỉ kết nối cấp 1 hoặc public (BR-PRO-01)
        dto.setContactEmail(allowed(vis, "contactEmail", self, isConnection) ? p.getContactEmail() : null);
        dto.setAvatarFileId(p.getAvatarFileId());
        dto.setCoverFileId(p.getCoverFileId());
        dto.setVisibility(vis);
        // TODO: ghi lượt xem nếu chủ bật + viewer không ở chế độ riêng tư (BR-PRO-02)
        return dto;
    }

    /** Xem trước hồ sơ như người lạ/kết nối (SFS-PRO-PRO-12). Dùng chung policy engine, không cấp quyền sửa. */
    @Transactional(readOnly = true)
    @Override
    public ProfileDto preview(UUID ownerId, String audience) {
        boolean asConnection = "connection".equalsIgnoreCase(audience);
        ProfileDto dto = viewProfile(ownerId, null, asConnection);
        dto.setPreview(true);
        return dto;
    }

    /** Cập nhật thông tin cá nhân của chính mình (SFS-PRO-PRO-02). Stale version bị chặn. */
    @Transactional
    @Override
    public ProfileDto updateOwnProfile(UUID ownerId, UpdateProfileRequest req) {
        if (req.getDisplayName() == null || req.getDisplayName().isBlank()) {
            throw new BadRequestException("Ho ten khong duoc de trong");
        }
        Profile p = profiles.findById(ownerId)
                .orElseGet(() -> Profile.builder().accountId(ownerId).build());
        if (!p.isActive()) throw new ResourceNotFoundException("Hồ sơ không khả dụng.");
        Long version = p.getVersion() == null ? -1L : p.getVersion();
        if (req.getExpectedVersion() != null && !req.getExpectedVersion().equals(version)) {
            throw new ConflictException("Hồ sơ đã thay đổi. Vui lòng tải lại.");
        }
        if (req.getContactEmail() != null && !req.getContactEmail().equals(p.getContactEmail())) {
            // shortcut: preserve the verified address until IAM supplies contact email verification.
            throw new BadRequestException("Đổi email liên hệ cần xác minh qua IAM.");
        }
        p.setDisplayName(req.getDisplayName().strip());
        p.setHeadline(req.getHeadline());
        p.setLocation(req.getLocation());
        if (req.getAbout() != null) {
            String about = req.getAbout().strip();
            p.setAbout(about.isEmpty() ? null : about);
        }
        profiles.saveAndFlush(p);
        return viewProfile(ownerId, ownerId, true);
    }

    /** Đổi quyền hiển thị từng trường, áp dụng ngay cho request mới (SFS-PRO-PRO-11). */
    @Transactional
    @Override
    public Map<String, String> updateVisibility(UUID ownerId, VisibilityRequest req) {
        for (Map.Entry<String, String> e : req.getVisibility().entrySet()) {
            String level = e.getValue();
            if (!List.of("PUBLIC", "CONNECTIONS", "SELF").contains(level)) {
                throw new BadRequestException("Muc hien thi khong hop le: " + e.getKey());
            }
            if (("displayName".equals(e.getKey()) || "avatar".equals(e.getKey())) && "SELF".equals(level)) {
                // BR-PRO-13: tên + avatar không được ẩn hoàn toàn với thành viên
                throw new ForbiddenException("Ten va anh dai dien khong duoc an hoan toan");
            }
        }
        Map<String, String> result = new HashMap<>();
        for (Map.Entry<String, String> e : req.getVisibility().entrySet()) {
            FieldVisibility v = visibilities.findByAccountIdAndFieldName(ownerId, e.getKey())
                    .orElse(FieldVisibility.builder().accountId(ownerId).fieldName(e.getKey()).build());
            v.setLevel(e.getValue());
            v.setVisibilityVersion(v.getVisibilityVersion() + 1);
            visibilities.save(v);
            result.put(e.getKey(), e.getValue());
        }
        // TODO: phát ProfileVisibilityChanged cho FE/SRCH (chỉ khi share bật), projection không thay quyền đọc live
        return result;
    }

    /** Bật/tắt thông báo thay đổi hồ sơ (SFS-PRO-PRO-13). Mặc định BẬT. */
    @Transactional
    @Override
    public boolean updateChangePreference(UUID ownerId, boolean enabled) {
        ProfileChangePreference pref = changePrefs.findById(ownerId)
                .orElse(ProfileChangePreference.builder().accountId(ownerId).build());
        pref.setNotifyEnabled(enabled);
        changePrefs.save(pref);
        return enabled;
    }

    /** Lưu trạng thái tìm việc, tách audience recruiter khỏi field privacy (SFS-PRO-PRO-15). */
    @Transactional
    @Override
    public JobSeekingPreference updateJobSeeking(UUID ownerId, JobSeekingRequest req) {
        JobSeekingPreference pref = jobSeeking.findById(ownerId)
                .orElse(JobSeekingPreference.builder().accountId(ownerId).build());
        pref.setEnabled(req.isEnabled());
        pref.setDesiredRole(req.getDesiredRole());
        pref.setExpectedSalary(req.getExpectedSalary());
        pref.setLocation(req.getLocation());
        pref.setWorkMode(req.getWorkMode());
        pref.setAvailableFrom(req.getAvailableFrom());
        if (req.getAudience() != null) {
            pref.setAudience(req.getAudience());
        }
        return jobSeeking.save(pref);
    }

    private Map<String, String> loadVisibility(UUID accountId) {
        Map<String, String> map = new HashMap<>();
        visibilities.findByAccountId(accountId).forEach(v -> map.put(v.getFieldName(), v.getLevel()));
        map.putIfAbsent("headline", "PUBLIC");
        map.putIfAbsent("location", "PUBLIC");
        map.putIfAbsent("contactEmail", "CONNECTIONS");
        return map;
    }

    private boolean allowed(Map<String, String> vis, String field, boolean self, boolean isConnection) {
        if (self) {
            return true;
        }
        String level = vis.getOrDefault(field, "PUBLIC");
        return switch (level) {
            case "PUBLIC" -> true;
            case "CONNECTIONS" -> isConnection;
            default -> false;
        };
    }

    @Transactional
    @Override
    public UUID updateAvatar(UUID ownerId, UUID fileId) {
        // TODO: MED kiểm JPG/PNG/GIF tĩnh 8MB + crop vuông + GOV policy
        Profile profile = profiles.findById(ownerId).orElseGet(() ->
                Profile.builder().accountId(ownerId).displayName("Member").build());
        profile.setAvatarFileId(fileId);
        profiles.save(profile);
        // TODO: release old usage tại MED sau commit
        return profile.getAvatarFileId();
    }

    @Transactional
    @Override
    public UUID updateCover(UUID ownerId, UUID fileId) {
        Profile profile = profiles.findById(ownerId).orElseGet(() ->
                Profile.builder().accountId(ownerId).displayName("Member").build());
        profile.setCoverFileId(fileId);
        profiles.save(profile);
        return profile.getCoverFileId();
    }
}
