package com.aresa.med.common;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** DEV ONLY: allowlist theo header X-Service-Name. Thay bằng mTLS/workload identity. */
@Component
public class InternalAuth {
    private final Set<String> allowed;

    public InternalAuth(@Value("${med.internal.allowed-services:pro,rec,org,msg,fe,ai,gov}") String csv) {
        this.allowed = Arrays.stream(csv.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).collect(Collectors.toSet());
    }

    public void require(String serviceName) {
        if (serviceName == null || !allowed.contains(serviceName)) {
            throw ApiException.forbidden("Service không được phép gọi endpoint nội bộ");
        }
    }
}
