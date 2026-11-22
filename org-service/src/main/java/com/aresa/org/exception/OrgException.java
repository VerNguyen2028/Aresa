package com.aresa.org.exception;

public class OrgException extends RuntimeException {
    private final int status;

    public OrgException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() { return status; }
}
