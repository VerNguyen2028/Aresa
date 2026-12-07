package com.example.oidcbff.security;

import com.example.oidcbff.domain.AppUser;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

/**
 * Normalizes Spring Security {@code ROLE_*} authorities into canonical Aresa application roles
 * ({@code USER}, {@code COMPANY}, {@code ADMIN}).
 */
public final class AppRoleExtractor {

    private AppRoleExtractor() {
    }

    public static List<String> extractAppRoles(Authentication authentication) {
        return extractAppRoles(authentication, null);
    }

    public static List<String> extractAppRoles(Authentication authentication, AppUser appUser) {
        Set<String> normalized = new LinkedHashSet<>();
        if (authentication != null) {
            for (GrantedAuthority authority : authentication.getAuthorities()) {
                String value = authority.getAuthority();
                if (value == null || !value.startsWith("ROLE_")) {
                    continue;
                }
                String raw = value.substring("ROLE_".length()).trim().toUpperCase(Locale.ROOT);
                switch (raw) {
                    case "ADMIN" -> normalized.add("ADMIN");
                    case "COMPANY", "EMPLOYER" -> normalized.add("COMPANY");
                    case "USER", "MEMBER" -> normalized.add("USER");
                    default -> {
                        // Ignore built-in Keycloak system roles such as OFFLINE_ACCESS or UMA_AUTHORIZATION.
                    }
                }
            }
        }
        if (appUser != null && "COMPANY".equalsIgnoreCase(appUser.getAccountType())) {
            normalized.add("COMPANY");
        }
        if (normalized.isEmpty()) {
            return List.of("USER");
        }
        return List.copyOf(normalized);
    }
}
