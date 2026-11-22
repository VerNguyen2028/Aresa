package com.aresa.rec.security;

import java.util.Set;
import java.util.UUID;

public record Actor(UUID userId, Set<String> roles, String bearerToken) {
    public Actor { roles = Set.copyOf(roles); }

    public boolean isAdmin() { return roles.contains("admin"); }
    public boolean isCompany() { return roles.contains("company"); }
    public boolean isMember() { return roles.contains("member"); }
}

