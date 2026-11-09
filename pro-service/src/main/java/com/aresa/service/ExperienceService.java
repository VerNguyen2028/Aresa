package com.aresa.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.ExperienceRequest;
import com.aresa.entity.Experience;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.ExperienceRepository;

import lombok.RequiredArgsConstructor;

/** CRUD kinh nghiệm làm việc (SFS-PRO-PRO-05). Liên kết tổ chức tối đa 1 trang/mục. */
@Service
@RequiredArgsConstructor
public class ExperienceService {

    private final ExperienceRepository experiences;

    @Transactional(readOnly = true)
    public List<Experience> list(UUID ownerId) {
        return experiences.findByAccountIdOrderByStartDateDesc(ownerId);
    }

    @Transactional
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
}
