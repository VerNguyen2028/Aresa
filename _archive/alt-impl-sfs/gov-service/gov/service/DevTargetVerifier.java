package com.aresa.gov.service;

import com.aresa.gov.domain.TargetType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** DEV STUB: luôn cho phép. Thay bằng gRPC client tới owner (fail-closed khi owner timeout). */
@Component
@Slf4j
public class DevTargetVerifier implements TargetVerifier {
    @Override
    public boolean canReport(TargetType type, String targetId, String reporterId) {
        log.debug("DevTargetVerifier: cho phép báo cáo {}:{} (chưa gọi owner)", type, targetId);
        return true;
    }
}
