package com.aresa.med.domain.exception;

/** Gốc của mọi lỗi nghiệp vụ. Không biết gì về HTTP; adapter web tự ánh xạ sang mã trạng thái. */
public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}
