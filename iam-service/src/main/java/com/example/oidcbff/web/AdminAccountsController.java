package com.example.oidcbff.web;

import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.domain.AppUserRepository;
import com.example.oidcbff.security.AppRoleExtractor;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Lightweight admin account management endpoints for the Next.js admin screen,
 * reached via Envoy route {@code /svc/iam/api/v1/admin/accounts}.
 */
@RestController
@RequestMapping("/api/v1/admin/accounts")
public class AdminAccountsController {

    private static final int PAGE_SIZE = 20;

    private final AppUserRepository appUserRepository;

    public AdminAccountsController(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @GetMapping
    public Map<String, Object> getAccounts(
            Authentication authentication,
            @AuthenticationPrincipal OidcUser oidcUser,
            @RequestParam(name = "id", required = false) String id,
            @RequestParam(name = "type", required = false, defaultValue = "MEMBER") String type,
            @RequestParam(name = "status", required = false, defaultValue = "") String status,
            @RequestParam(name = "q", required = false, defaultValue = "") String q,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page) {

        requireAdmin(authentication, oidcUser);

        if (StringUtils.hasText(id)) {
            AppUser target = findNonDeletedUser(id);
            return toAccountDto(target);
        }

        String normalizedType = "COMPANY".equalsIgnoreCase(type) ? "COMPANY" : "MEMBER";
        String normalizedStatus = status != null ? status.trim().toUpperCase(Locale.ROOT) : "";
        String query = q != null ? q.trim().toLowerCase(Locale.ROOT) : "";
        int safePage = Math.max(0, page);

        List<AppUser> filtered = appUserRepository.findAll().stream()
                .filter(user -> !user.isDeleted())
                .filter(user -> normalizedType.equalsIgnoreCase(user.getAccountType()))
                .filter(user -> normalizedStatus.isEmpty() || normalizedStatus.equalsIgnoreCase(user.getStatus()))
                .filter(user -> matchesQuery(user, query))
                .sorted(Comparator.comparing(AppUser::getCreatedAt).reversed())
                .toList();

        int fromIndex = safePage * PAGE_SIZE;
        if (fromIndex >= filtered.size()) {
            return Map.of("items", List.of(), "hasNext", false);
        }
        int toIndex = Math.min(filtered.size(), fromIndex + PAGE_SIZE);
        List<Map<String, Object>> items = filtered.subList(fromIndex, toIndex).stream()
                .map(AdminAccountsController::toAccountDto)
                .toList();
        boolean hasNext = toIndex < filtered.size();

        return Map.of("items", items, "hasNext", hasNext);
    }

    @PatchMapping
    public ResponseEntity<Void> decideAccount(
            Authentication authentication,
            @AuthenticationPrincipal OidcUser oidcUser,
            @RequestParam(name = "id") String id,
            @RequestBody(required = false) DecisionRequest request) {

        requireAdmin(authentication, oidcUser);
        if (request == null || !StringUtils.hasText(request.action())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu thao tác xử lý.");
        }

        AppUser target = findNonDeletedUser(id);
        if (request.version() != null && target.getRecordVersion() != request.version()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trạng thái tài khoản đã thay đổi.");
        }

        try {
            target.applyAdminDecision(request.action(), request.reason());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        appUserRepository.save(target);
        return ResponseEntity.noContent().build();
    }

    private void requireAdmin(Authentication authentication, OidcUser oidcUser) {
        AppUser caller = oidcUser != null
                ? appUserRepository.findByKeycloakSub(oidcUser.getSubject()).orElse(null)
                : null;
        if (!AppRoleExtractor.extractAppRoles(authentication, caller).contains("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cần quyền quản trị hệ thống.");
        }
    }

    private AppUser findNonDeletedUser(String rawId) {
        UUID uuid;
        try {
            uuid = UUID.fromString(rawId.trim());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản.");
        }
        return appUserRepository.findById(uuid)
                .filter(user -> !user.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản."));
    }

    private static boolean matchesQuery(AppUser user, String query) {
        if (!StringUtils.hasText(query)) {
            return true;
        }
        String email = user.getEmail() != null ? user.getEmail().toLowerCase(Locale.ROOT) : "";
        String fullName = user.getFullName() != null ? user.getFullName().toLowerCase(Locale.ROOT) : "";
        String username = user.getPreferredUsername() != null ? user.getPreferredUsername().toLowerCase(Locale.ROOT) : "";
        return email.contains(query) || fullName.contains(query) || username.contains(query);
    }

    private static Map<String, Object> toAccountDto(AppUser user) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", user.getId().toString());
        dto.put("email", user.getEmail());
        String displayName = StringUtils.hasText(user.getFullName())
                ? user.getFullName()
                : user.getPreferredUsername();
        dto.put("displayName", displayName);
        dto.put("joinedAt", user.getCreatedAt().toString());
        dto.put("status", user.getStatus());
        dto.put("type", user.getAccountType());
        dto.put("reason", user.getStatusReason());
        dto.put("version", user.getRecordVersion());
        return dto;
    }

    public record DecisionRequest(String action, Integer version, String reason) {
    }
}
