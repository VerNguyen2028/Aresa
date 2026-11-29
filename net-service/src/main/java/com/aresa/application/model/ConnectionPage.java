package com.aresa.application.model;

import java.util.List;

public record ConnectionPage(List<ConnectionView> items, String nextCursor) {}
