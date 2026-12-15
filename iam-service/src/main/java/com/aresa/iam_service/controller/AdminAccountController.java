package com.aresa.iam_service.controller;

import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.repository.AdminAccountRepository.ManagedAccount;
import com.aresa.iam_service.repository.AdminAccountRepository.AccountTotals;
import com.aresa.iam_service.service.AdminAccountService;
import com.aresa.iam_service.service.AdminAccountService.AccountPage;
import com.aresa.iam_service.service.AdminAccountService.Action;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.Principal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/accounts")
public class AdminAccountController {
    public record Decision(@NotNull Action action, @NotNull @Min(1) Long version,
                           @NotBlank @Size(max = 1000) String reason) {}

    private final AdminAccountService accounts;

    public AdminAccountController(AdminAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    public AccountPage list(@RequestParam(defaultValue = "MEMBER") @Pattern(regexp = "MEMBER|COMPANY") String type,
                            @RequestParam(defaultValue = "") @Pattern(regexp = "ACTIVE|LOCKED|INACTIVE|") String status,
                            @RequestParam(defaultValue = "") @Size(max = 120) String q,
                            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page) {
        return accounts.list(type, status, q, page);
    }

    @GetMapping("/summary")
    public AccountTotals totals() { return accounts.totals(); }

    @GetMapping("/{id}")
    public ManagedAccount detail(@PathVariable UUID id) {
        return accounts.find(id.toString());
    }

    @PatchMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable UUID id, @Valid @RequestBody Decision decision, Principal actor,
                       @CookieValue(value = "XSRF-TOKEN", required = false) String csrf,
                       @RequestHeader(value = "X-XSRF-TOKEN", required = false) String supplied) {
        // Resource-server authentication reads its bearer token from a cookie, so require CSRF here too.
        if (csrf == null || csrf.isBlank() || supplied == null || !MessageDigest.isEqual(
                csrf.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) {
            throw IamException.forbidden("IAM_CSRF_REQUIRED", "Không thể xác minh yêu cầu quản trị.");
        }
        accounts.decide(actor.getName(), id.toString(), decision.version(), decision.action(), decision.reason());
    }
}
