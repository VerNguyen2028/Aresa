package com.aresa.org.adapter.in.web;

import com.aresa.org.application.dto.CompanyManagementResponse;
import com.aresa.org.adapter.in.web.dto.CompanyProfileRequest;
import com.aresa.org.application.dto.CompanyResponse;
import com.aresa.org.adapter.in.web.dto.DeactivateCompanyRequest;
import com.aresa.org.application.dto.PageResponse;
import com.aresa.org.application.dto.RecruitmentAccessResponse;
import com.aresa.org.adapter.in.web.dto.UpdateCompanyRequest;
import com.aresa.org.application.dto.VerificationResponse;
import com.aresa.org.adapter.in.web.dto.VerificationSubmissionRequest;
import com.aresa.org.application.port.in.CompanyUseCases;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {
    private final CompanyUseCases service;

    public CompanyController(CompanyUseCases service) { this.service = service; }

    @GetMapping
    public PageResponse<CompanyResponse> list(@RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return service.list(page, size);
    }

    @GetMapping("/{companyId}")
    public CompanyResponse get(@PathVariable UUID companyId) { return service.get(companyId); }

    @GetMapping(value = "/logos/{fileId}", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] publicLogo(@PathVariable UUID fileId) { return service.publicLogo(fileId); }

    @GetMapping("/managed/list")
    public PageResponse<CompanyManagementResponse> managedCompanies(
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return service.managedCompanies(page, size, JwtActor.from(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyManagementResponse create(@Valid @RequestBody CompanyProfileRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.create(request.toInput(), JwtActor.from(jwt));
    }

    @GetMapping("/{companyId}/manage")
    public CompanyManagementResponse manage(@PathVariable UUID companyId, @AuthenticationPrincipal Jwt jwt) {
        return service.manage(companyId, JwtActor.from(jwt));
    }

    @PutMapping("/{companyId}/manage")
    public CompanyManagementResponse update(@PathVariable UUID companyId,
            @Valid @RequestBody UpdateCompanyRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.update(companyId, request.toInput(), JwtActor.from(jwt));
    }

    @GetMapping("/{companyId}/recruitment-access")
    public RecruitmentAccessResponse recruitmentAccess(@PathVariable UUID companyId, @AuthenticationPrincipal Jwt jwt) {
        return service.recruitmentAccess(companyId, JwtActor.from(jwt));
    }

    @GetMapping("/{companyId}/verification")
    public VerificationResponse verification(@PathVariable UUID companyId, @AuthenticationPrincipal Jwt jwt) {
        return service.verification(companyId, JwtActor.from(jwt));
    }

    @PostMapping("/{companyId}/verification")
    public VerificationResponse submitVerification(@PathVariable UUID companyId,
            @Valid @RequestBody VerificationSubmissionRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.submitVerification(companyId, request.toInput(), JwtActor.from(jwt));
    }

    @PostMapping("/{companyId}/deactivate")
    public CompanyManagementResponse deactivate(@PathVariable UUID companyId,
            @Valid @RequestBody DeactivateCompanyRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.deactivate(companyId, request.toInput(), JwtActor.from(jwt));
    }
}
