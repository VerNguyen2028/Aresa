package com.aresa.gov.common;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** DEV ONLY: allowlist theo header X-Service-Name. Thay bằng mTLS/workload identity. */
@Component
public class InternalAuth {
    private final Set<String> allowed;

    public InternalAuth(@Value("${gov.internal.allowed-services:iam,fe,org,rec,msg,pro}") String csv) {
        this.allowed = Arrays.stream(csv.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).collect(Collectors.toSet());
    }

    public void require(String serviceName) {
        if (serviceName == null || !allowed.contains(serviceName)) {
            throw ApiException.forbidden("Service không được phép gọi endpoint nội bộ");
        }
    }
}
