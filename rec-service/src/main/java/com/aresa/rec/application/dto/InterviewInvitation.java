package com.aresa.rec.application.dto;

import java.time.Instant;

public record InterviewInvitation(Details details, Attachment attachment) {
    public record Details(String subject, Instant startsAt, String format, String location,
                          String meetingUrl, String contact, String message) {}

    public record Attachment(String name, String mimeType, int size) {}
}
