package com.aresa.rec.adapter.in.web;

import com.aresa.rec.security.Actor;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

public final class JwtActor {
    private JwtActor() {}

    public static Actor from(Jwt jwt) {
        if (jwt == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        try {
            List<String> roles = jwt.getClaimAsStringList("roles");
            return new Actor(UUID.fromString(jwt.getSubject()), normalize(roles), jwt.getTokenValue());
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account identity");
        }
    }

    private static Set<String> normalize(List<String> roles) {
        if (roles == null) return Set.of();
        return roles.stream().map(role -> switch (role.toUpperCase(Locale.ROOT)) {
            case "USER", "MEMBER" -> "member";
            case "COMPANY", "EMPLOYER" -> "company";
            case "ADMIN" -> "admin";
            default -> role.toLowerCase(Locale.ROOT);
        }).collect(Collectors.toUnmodifiableSet());
    }
}
