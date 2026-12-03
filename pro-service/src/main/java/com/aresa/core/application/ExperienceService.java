package com.aresa.core.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.ExperienceRequest;
import com.aresa.core.model.Experience;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.core.port.out.ExperienceStore;

import com.aresa.core.port.in.ExperienceUseCase;

import lombok.RequiredArgsConstructor;

/** CRUD kinh nghiệm làm việc (SFS-PRO-PRO-05). Liên kết tổ chức tối đa 1 trang/mục. */
@Service
@RequiredArgsConstructor
public class ExperienceService implements ExperienceUseCase {

    private final ExperienceStore experiences;

    @Transactional(readOnly = true)
    @Override
    public List<Experience> list(UUID ownerId) {
        return experiences.findByAccountIdOrderByStartDateDesc(ownerId);
    }

    @Transactional
    @Override
    public Experience create(UUID ownerId, ExperienceRequest req) {
        validate(req);
        Experience e = Experience.builder()
                .accountId(ownerId)
                .title(req.getTitle().trim())
                .companyText(req.getCompanyText())
                .organizationId(req.getOrganizationId())
                .startDate(req.getStartDate())
                .endDate(req.isCurrent() ? null : req.getEndDate())
                .current(req.isCurrent())
                .description(req.getDescription())
                .createdAt(Instant.now())
                .build();
        return experiences.save(e);
        // TODO: phát ProfileChanged; FE nhận activity chỉ khi change-preference bật
    }

    @Transactional
    @Override
    public Experience update(UUID ownerId, UUID id, ExperienceRequest req) {
        validate(req);
        Experience e = experiences.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Kinh nghiem khong ton tai"));
        if (!e.getAccountId().equals(ownerId)) {
            throw new ForbiddenException("Khong duoc sua kinh nghiem cua nguoi khac");
        }
        e.setTitle(req.getTitle().trim());
        e.setCompanyText(req.getCompanyText());
        e.setOrganizationId(req.getOrganizationId());
        e.setStartDate(req.getStartDate());
        e.setEndDate(req.isCurrent() ? null : req.getEndDate());
        e.setCurrent(req.isCurrent());
        e.setDescription(req.getDescription());
        return experiences.save(e);
    }

    @Transactional
    @Override
    public void delete(UUID ownerId, UUID id) {
        Experience e = experiences.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Kinh nghiem khong ton tai"));
        if (!e.getAccountId().equals(ownerId)) {
            throw new ForbiddenException("Khong duoc xoa kinh nghiem cua nguoi khac");
        }
        experiences.delete(e);
    }

    private void validate(ExperienceRequest req) {
        if (req.getDescription() != null && req.getDescription().length() > 2000) {
            throw new BadRequestException("Mo ta toi da 2000 ky tu");
        }
        if (!req.isCurrent() && req.getStartDate() != null && req.getEndDate() != null
                && req.getEndDate().isBefore(req.getStartDate())) {
            throw new BadRequestException("Ngay ket thuc phai sau ngay bat dau");
        }
    }

    @Transactional(readOnly = true)
    @Override
    public List<Experience> listCompanyMembers(UUID companyId, int page, int size) {
        // TODO: ORG kiểm trang active; NET/visibility lọc từng hồ sơ; MVP trả current experiences
        List<Experience> all = experiences.findByOrganizationIdAndCurrentTrue(companyId);
        int capped = Math.min(size, 50);
        int from = Math.min(page * capped, all.size());
        int to = Math.min(from + capped, all.size());
        return all.subList(from, to);
    }
}
