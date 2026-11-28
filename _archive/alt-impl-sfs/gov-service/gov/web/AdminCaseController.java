package com.aresa.gov.web;

import com.aresa.gov.common.Principal;
import com.aresa.gov.domain.CaseStatus;
import com.aresa.gov.dto.GovDtos.*;
import com.aresa.gov.service.CaseService;
import com.aresa.gov.service.EnforcementService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminCaseController {
    private final CaseService cases;
    private final EnforcementService enforcement;

    @GetMapping("/cases")
    public PageResult<CaseSummary> list(@RequestHeader("X-User-Id") String uid,
                                        @RequestHeader(value = "X-Permissions", required = false) String perms,
                                        @RequestParam(required = false) CaseStatus status,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return cases.list(Principal.of(uid, perms), status, page, size);
    }

    @GetMapping("/cases/{id}")
    public CaseDetail get(@RequestHeader("X-User-Id") String uid,
                          @RequestHeader(value = "X-Permissions", required = false) String perms,
                          @PathVariable UUID id) {
        return cases.get(Principal.of(uid, perms), id);
    }

    @PostMapping("/cases/{id}/decisions")
    public DecisionResponse decide(@RequestHeader("X-User-Id") String uid,
                                   @RequestHeader(value = "X-Permissions", required = false) String perms,
                                   @PathVariable UUID id, @Valid @RequestBody DecideRequest body) {
        return cases.decide(Principal.of(uid, perms), id, body);
    }

    @PostMapping("/enforcement-actions/{id}/retry")
    public ActionView retry(@RequestHeader("X-User-Id") String uid,
                            @RequestHeader(value = "X-Permissions", required = false) String perms,
                            @PathVariable UUID id) {
        return enforcement.retry(Principal.of(uid, perms), id);
    }
}
