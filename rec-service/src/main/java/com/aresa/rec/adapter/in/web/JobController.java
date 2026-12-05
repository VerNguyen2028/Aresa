package com.aresa.rec.adapter.in.web;

import com.aresa.rec.application.dto.*;
import com.aresa.rec.adapter.in.web.dto.JobContentRequest;
import com.aresa.rec.adapter.in.web.dto.JobDeadlineRequest;
import com.aresa.rec.adapter.in.web.dto.VersionRequest;
import com.aresa.rec.application.port.in.RecruitmentUseCases;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class JobController {
    private final RecruitmentUseCases service;
    public JobController(RecruitmentUseCases service) { this.service = service; }

    @GetMapping("/jobs")
    public PageResponse<JobResponse> published(@RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return service.publishedJobs(page, size);
    }

    @GetMapping("/jobs/{id}")
    public JobResponse publishedJob(@PathVariable UUID id) { return service.publishedJob(id); }

    @GetMapping("/companies/{companyId}/jobs")
    public PageResponse<JobResponse> companyJobs(@PathVariable UUID companyId,
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
            @RequestParam(defaultValue = "ALL") JobListing listing) {
        return service.companyJobs(companyId, JwtActor.from(jwt), listing, page, size);
    }

    @GetMapping("/companies/{companyId}/jobs/{id}")
    public JobResponse companyJob(@PathVariable UUID companyId, @PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return service.companyJob(companyId, id, JwtActor.from(jwt));
    }

    @PostMapping("/companies/{companyId}/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(@PathVariable UUID companyId, @Valid @RequestBody JobContentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.createJob(companyId, request.toInput(), JwtActor.from(jwt));
    }

    @PutMapping("/jobs/{id}")
    public JobResponse update(@PathVariable UUID id, @Valid @RequestBody JobContentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.updateDraft(id, request.toInput(), JwtActor.from(jwt));
    }

    @PostMapping("/jobs/{id}/publish")
    public JobResponse publish(@PathVariable UUID id, @Valid @RequestBody VersionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.publish(id, request.toInput(), JwtActor.from(jwt));
    }

    @PostMapping("/jobs/{id}/close")
    public JobResponse close(@PathVariable UUID id, @Valid @RequestBody VersionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.close(id, request.toInput(), JwtActor.from(jwt));
    }

    @PostMapping("/jobs/{id}/pause")
    public JobResponse pause(@PathVariable UUID id, @Valid @RequestBody VersionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.pause(id, request.toInput(), JwtActor.from(jwt));
    }

    @PostMapping("/jobs/{id}/reopen")
    public JobResponse reopen(@PathVariable UUID id, @Valid @RequestBody ReopenRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.reopen(id, new com.aresa.rec.application.dto.JobDeadlineRequest(
                request.applicationDeadline(), request.version()), JwtActor.from(jwt));
    }

    public record ReopenRequest(@NotNull @PositiveOrZero Long version, Instant applicationDeadline) {}

    @PostMapping("/jobs/{id}/renew")
    public JobResponse renew(@PathVariable UUID id, @Valid @RequestBody JobDeadlineRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.renew(id, request.toInput(), JwtActor.from(jwt));
    }

    @PostMapping("/jobs/{id}/repost")
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse repost(@PathVariable UUID id, @Valid @RequestBody JobDeadlineRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.repost(id, request.toInput(), JwtActor.from(jwt));
    }

    @DeleteMapping("/jobs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @Valid @RequestBody VersionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        service.deleteJob(id, request.toInput(), JwtActor.from(jwt));
    }
}
