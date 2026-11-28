package com.aresa.gov.common;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * DEV ONLY: danh tính lấy từ header X-User-Id / X-Permissions.
 * Khi có IAM + Gateway (JWT, ValidateSession) thì thay bằng principal đã xác minh,
 * KHÔNG tin header do client gửi.
 */
public record Principal(String userId, Set<String> permissions) {

    public static Principal of(String userId, String permissionsHeader) {
        Set<String> p = (permissionsHeader == null || permissionsHeader.isBlank())
                ? Set.of()
                : Arrays.stream(permissionsHeader.split(","))
                        .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        return new Principal(userId, p);
    }

    public void require(String permission) {
        if (!permissions.contains(permission)) {
            throw ApiException.forbidden("Thiếu quyền " + permission);
        }
    }
}
