package com.aresa.core.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.core.model.Certificate;
import com.aresa.core.model.Education;
import com.aresa.core.model.FeaturedReference;
import com.aresa.core.model.Skill;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.core.port.out.CertificateStore;
import com.aresa.core.port.out.EducationStore;
import com.aresa.core.port.out.FeaturedStore;
import com.aresa.core.port.out.SkillStore;

import com.aresa.core.port.in.CatalogUseCase;

import lombok.RequiredArgsConstructor;

/** Nghiệp vụ kỹ năng/học vấn/chứng chỉ/featured (SFS-PRO-PRO-06→10). Giới hạn số lượng + unique được giữ tại DB. */
@Service
@RequiredArgsConstructor
public class CatalogService implements CatalogUseCase {

    private final SkillStore skills;
    private final EducationStore educations;
    private final CertificateStore certificates;
    private final FeaturedStore featured;

    // ---- Skills: tối đa 50, tên trùng chuẩn hóa không tạo mới ----
    @Transactional(readOnly = true)
    @Override
    public List<Skill> listSkills(UUID ownerId) {
        return skills.findByAccountIdOrderBySortOrderAsc(ownerId);
    }

    @Transactional
    @Override
    public Skill addSkill(UUID ownerId, String name) {
        if (name == null || name.isBlank()) {
            throw new BadRequestException("Ten ky nang khong duoc de trong");
        }
        if (name.strip().length() > 255) {
            throw new BadRequestException("Tên kỹ năng tối đa 255 ký tự.");
        }
        String norm = name.trim().toLowerCase();
        if (skills.existsByAccountIdAndNameNorm(ownerId, norm)) {
            throw new ConflictException("Ky nang da ton tai");
        }
        if (skills.countByAccountId(ownerId) >= 50) {
            throw new ConflictException("Toi da 50 ky nang");
        }
        int order = (int) skills.countByAccountId(ownerId);
        return skills.save(Skill.builder().accountId(ownerId).name(name.trim()).nameNorm(norm).sortOrder(order).build());
    }

    @Transactional
    @Override
    public void removeSkill(UUID ownerId, UUID skillId) {
        Skill s = skills.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Ky nang khong ton tai"));
        if (!s.getAccountId().equals(ownerId)) {
            throw new ForbiddenException("Khong duoc xoa ky nang cua nguoi khac");
        }
        skills.delete(s);
    }

    // ---- Education ----
    @Transactional(readOnly = true)
    @Override
    public List<Education> listEducation(UUID ownerId) {
        return educations.findByAccountId(ownerId);
    }

    @Transactional
    @Override
    public Education addEducation(Education e) {
        validateEducation(e);
        return educations.save(e);
    }

    @Transactional
    @Override
    public Education updateEducation(UUID ownerId, UUID id, Education values) {
        validateEducation(values);
        Education existing = ownEducation(ownerId, id);
        existing.setSchoolText(values.getSchoolText());
        if (values.getOrganizationId() != null) existing.setOrganizationId(values.getOrganizationId());
        existing.setDegree(values.getDegree());
        existing.setMajor(values.getMajor());
        existing.setStartYear(values.getStartYear());
        existing.setEndYear(values.getEndYear());
        existing.setDescription(values.getDescription());
        return educations.save(existing);
    }

    @Transactional
    @Override
    public void removeEducation(UUID ownerId, UUID id) {
        educations.delete(ownEducation(ownerId, id));
    }

    private Education ownEducation(UUID ownerId, UUID id) {
        return educations.findByIdAndAccountId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mục học vấn."));
    }

    private void validateEducation(Education e) {
        if (e.getDescription() != null && e.getDescription().length() > 3000) {
            throw new BadRequestException("Mo ta hoc van toi da 3000 ky tu");
        }
        if (e.getStartYear() != null && e.getEndYear() != null && e.getEndYear() < e.getStartYear()) {
            throw new BadRequestException("Nam ket thuc phai sau nam bat dau");
        }
    }

    // ---- Certificates: URL sai là warning vẫn cho lưu (SRS), tên ≤200 ----
    @Transactional
    @Override
    public Certificate addCertificate(Certificate c) {
        if (c.getName() == null || c.getName().length() > 200) {
            throw new BadRequestException("Ten chung chi toi da 200 ky tu");
        }
        // TODO: kiểm URL verify, lỗi chỉ warning kèm DTO
        return certificates.save(c);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Certificate> listCertificates(UUID ownerId) {
        return certificates.findByAccountId(ownerId);
    }

    // ---- Featured: tối đa 10, lưu reference ----
    @Transactional(readOnly = true)
    @Override
    public List<FeaturedReference> listFeatured(UUID ownerId) {
        return featured.findByAccountIdOrderBySortOrderAsc(ownerId);
    }

    @Transactional
    @Override
    public FeaturedReference addFeatured(FeaturedReference ref) {
        if (featured.countByAccountId(ref.getAccountId()) >= 10) {
            throw new ConflictException("Toi da 10 muc noi bat");
        }
        if (!List.of("POST", "LINK", "FILE").contains(ref.getType())) {
            throw new BadRequestException("Loai featured khong hop le");
        }
        // TODO: nếu FILE kiểm MED PDF/ảnh/video ≤100MB; nếu POST kiểm FE bài gốc còn quyền
        return featured.save(ref);
    }

    @Transactional
    @Override
    public void removeFeatured(UUID ownerId, UUID id) {
        FeaturedReference ref = featured.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Muc noi bat khong ton tai"));
        if (!ref.getAccountId().equals(ownerId)) {
            throw new ForbiddenException("Khong duoc xoa muc cua nguoi khac");
        }
        featured.delete(ref);
        // TODO: release file usage tại MED sau commit
    }
}
