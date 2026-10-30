package com.aresa.iam_service.exception;

public class IamException extends RuntimeException {

    private final int status;
    private final String code;
    private final boolean retryable;

    public IamException(int status, String code, String message, boolean retryable) {
        super(message);
        this.status = status;
        this.code = code;
        this.retryable = retryable;
    }

    public int status() { return status; }
    public String code() { return code; }
    public boolean retryable() { return retryable; }

    public static IamException badRequest(String code, String message) {
        return new IamException(400, code, message, false);
    }

    public static IamException unAuthenticated(String code, String message) {
        return new IamException(401, code, message, false);
    }

    public static IamException conflict(String code, String message) {
        return new IamException(409, code, message, false);
    }

    public static IamException forbidden(String code, String message) {
        return new IamException(403, code, message, false);
    }
    public static IamException unavailable(String code, String message) {
        return new IamException(503, code, message, true);
    }


}
