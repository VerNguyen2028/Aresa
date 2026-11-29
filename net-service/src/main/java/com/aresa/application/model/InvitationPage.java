package com.aresa.application.model;

import java.util.List;

public record InvitationPage(List<InvitationView> items, String nextCursor) {}
