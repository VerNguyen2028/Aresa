package com.aresa.med.web;

import com.aresa.med.common.InternalAuth;
import com.aresa.med.dto.MedDtos.*;
import com.aresa.med.service.UsageService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Endpoint nội bộ cho PRO/REC/ORG/MSG/FE/AI. Không public qua Gateway. */
@RestController
@RequestMapping("/internal/usages")
@RequiredArgsConstructor
public class InternalUsageController {
    private final UsageService service;
    private final InternalAuth auth;

    @PostMapping("/reserve")
    public UsageResponse reserve(@RequestHeader("X-Service-Name") String svc, @Valid @RequestBody ReserveRequest body) {
        auth.require(svc);
        return service.reserve(body);
    }

    @PostMapping("/commit")
    public UsageResponse commit(@RequestHeader("X-Service-Name") String svc, @Valid @RequestBody CommitRequest body) {
        auth.require(svc);
        return service.commit(body);
    }

    @PostMapping("/release")
    public UsageStatusResponse release(@RequestHeader("X-Service-Name") String svc, @Valid @RequestBody ReleaseRequest body) {
        auth.require(svc);
        return service.release(body);
    }

    @PostMapping("/{usageId}/lifecycle-release")
    public UsageStatusResponse lifecycleRelease(@RequestHeader("X-Service-Name") String svc, @PathVariable UUID usageId,
                                                @Valid @RequestBody LifecycleReleaseRequest body) {
        auth.require(svc);
        return service.lifecycleRelease(usageId, body);
    }

    @GetMapping("/status")
    public UsageStatusResponse status(@RequestHeader("X-Service-Name") String svc, @RequestParam String ownerService,
                                      @RequestParam String operationId, @RequestParam String usagePurpose) {
        auth.require(svc);
        return service.status(ownerService, operationId, usagePurpose);
    }
}
