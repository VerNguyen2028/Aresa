package com.aresa.med.application.port.in;

/** idempotencyKey được mang theo cho contract; hiện việc gửi lại được chặn bằng trạng thái tệp. */
public record CompleteUploadCommand(String clientChecksum, String idempotencyKey) {
}
