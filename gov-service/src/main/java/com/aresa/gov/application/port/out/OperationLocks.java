package com.aresa.gov.application.port.out;

/**
 * Khóa tuần tự theo khóa nghiệp vụ, tự nhả khi giao dịch kết thúc. Dùng thay cho partial unique index
 * (Hibernate ddl-auto không tạo được). Chỉ gọi bên trong giao dịch.
 */
public interface OperationLocks {
    void acquire(String key);
}
