package com.aresa.gov.web;

import com.aresa.gov.common.InternalAuth;
import com.aresa.gov.dto.GovDtos.*;
import com.aresa.gov.service.ContentCheckService;
import com.aresa.gov.service.EnforcementService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Endpoint nội bộ (không public qua Gateway). */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalController {
    private final ContentCheckService contentCheck;
    private final EnforcementService enforcement;
    private final InternalAuth internalAuth;

    /** GOV-X02: FE/PRO gọi trước khi publish. */
    @PostMapping("/content-check")
    public ContentCheckResponse check(@RequestHeader("X-Service-Name") String svc,
                                      @Valid @RequestBody ContentCheckRequest body) {
        internalAuth.require(svc);
        return contentCheck.check(body);
    }

    /** Owner ACK sau khi thi hành lệnh kiểm duyệt (idempotent). */
    @PostMapping("/enforcement-actions/{id}/ack")
    public ActionView ack(@RequestHeader("X-Service-Name") String svc, @PathVariable UUID id,
                          @Valid @RequestBody AckRequest body) {
        return enforcement.ack(svc, id, body);
    }
}
