package com.aresa.gov.service;

import com.aresa.gov.common.Principal;
import com.aresa.gov.domain.AdminAudit;
import com.aresa.gov.dto.GovDtos.AuditView;
import com.aresa.gov.dto.GovDtos.PageResult;
import com.aresa.gov.repository.AdminAuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AdminAuditRepository repo;

    /** Gọi trong transaction của nghiệp vụ để audit không phụ thuộc sampling/log. */
    public void write(String actor, String action, String resourceType, String resourceId, String detail) {
        AdminAudit a = new AdminAudit();
        a.setActorId(actor);
        a.setAction(action);
        a.setResourceType(resourceType);
        a.setResourceId(resourceId);
        a.setDetail(detail == null ? null : detail.substring(0, Math.min(detail.length(), 500)));
        repo.save(a);
    }

    @Transactional(readOnly = true)
    public PageResult<AuditView> list(Principal p, int page, int size) {
        p.require("audit.read");
        Page<AdminAudit> r = repo.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new PageResult<>(r.map(a -> new AuditView(a.getId(), a.getActorId(), a.getAction(),
                a.getResourceType(), a.getResourceId(), a.getDetail(), a.getCreatedAt())).getContent(),
                r.getNumber(), r.getSize(), r.getTotalElements());
    }
}
