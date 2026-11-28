package com.aresa.gov.web;

import com.aresa.gov.common.Principal;
import com.aresa.gov.dto.GovDtos.AuditView;
import com.aresa.gov.dto.GovDtos.MetricsResponse;
import com.aresa.gov.dto.GovDtos.PageResult;
import com.aresa.gov.service.AuditService;
import com.aresa.gov.service.MetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminInfoController {
    private final AuditService audit;
    private final MetricsService metrics;

    @GetMapping("/audit")
    public PageResult<AuditView> audit(@RequestHeader("X-User-Id") String uid,
                                       @RequestHeader(value = "X-Permissions", required = false) String perms,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return audit.list(Principal.of(uid, perms), page, size);
    }

    @GetMapping("/metrics")
    public MetricsResponse metrics(@RequestHeader("X-User-Id") String uid,
                                   @RequestHeader(value = "X-Permissions", required = false) String perms) {
        return metrics.get(Principal.of(uid, perms));
    }
}
