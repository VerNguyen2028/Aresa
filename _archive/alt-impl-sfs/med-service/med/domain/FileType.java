package com.aresa.med.domain;

public enum FileType {
    PDF("application/pdf"),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PNG("image/png"),
    JPG("image/jpeg"),
    GIF("image/gif"),
    MP4("video/mp4"),
    TEXT("text/plain");

    private final String contentType;

    FileType(String contentType) { this.contentType = contentType; }

    public String contentType() { return contentType; }
}
