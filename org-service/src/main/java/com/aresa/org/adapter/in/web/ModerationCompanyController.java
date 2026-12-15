package com.aresa.org.adapter.in.web;

import com.aresa.org.application.port.out.CompanyPages;
import com.aresa.org.exception.OrgException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ModerationCompanyController {
    private final CompanyPages companies;
    private final byte[] token;

    public ModerationCompanyController(CompanyPages companies, @Value("${GOV_MODERATION_TOKEN:}") String token) {
        this.companies = companies;
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    @GetMapping("/internal/moderation/companies/{id}/owner")
    public Owner owner(@PathVariable UUID id,
            @RequestHeader(name = "X-Service-Token", required = false) String credential) {
        if (token.length < 32 || credential == null
                || !MessageDigest.isEqual(token, credential.getBytes(StandardCharsets.UTF_8))) {
            throw new OrgException(403, "Yêu cầu phải đến từ dịch vụ được phép.");
        }
        return companies.findByCompanyId(id).map(company -> new Owner(company.getCreatedByUserId()))
                .orElseThrow(() -> new OrgException(404, "Không tìm thấy doanh nghiệp."));
    }

    public record Owner(UUID accountId) {}
}
