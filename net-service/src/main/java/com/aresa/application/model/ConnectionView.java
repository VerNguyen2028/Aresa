package com.aresa.application.model;

import java.time.LocalDateTime;

public record ConnectionView(String id, String userId, LocalDateTime connectedAt) {}
