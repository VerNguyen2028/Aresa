package com.aresa.dto;

/**
 * NET dùng cùng envelope {code,message,data,correlationId} như FE và các service khác.
 * Chỉ coi là thành công khi code == SUCCESS; mọi trường hợp khác (kể cả thiếu code) là lỗi → fail-closed.
 */
@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public record NetEnvelope<T>(String code, T data) {
    public boolean ok() {
        return "SUCCESS".equals(code);
    }
}
