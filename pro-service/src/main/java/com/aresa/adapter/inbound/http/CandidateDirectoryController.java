package com.aresa.adapter.inbound.http;

import com.aresa.common.ApiResponse;
import com.aresa.core.port.in.CandidateDirectory;
import com.aresa.core.port.in.CandidateDirectory.Candidate;
import com.aresa.core.port.in.CandidateDirectory.Career;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/candidate-directory")
class CandidateDirectoryController {
    private final CandidateDirectory directory;

    CandidateDirectoryController(CandidateDirectory directory) {
        this.directory = directory;
    }

    @GetMapping
    ApiResponse<List<Candidate>> list(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(directory.list().stream()
                .filter(candidate -> !candidate.accountId().toString().equals(jwt.getSubject())).toList());
    }

    @GetMapping("/{accountId}")
    ResponseEntity<ApiResponse<Candidate>> candidate(@PathVariable UUID accountId) {
        return ResponseEntity.of(directory.find(accountId).map(ApiResponse::ok));
    }

    @GetMapping("/{accountId}/career")
    ResponseEntity<ApiResponse<Career>> career(@PathVariable UUID accountId) {
        return ResponseEntity.of(directory.career(accountId).map(ApiResponse::ok));
    }

    @GetMapping(value = "/{accountId}/portrait", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> portrait(@PathVariable UUID accountId) {
        return directory.portrait(accountId)
                .map(bytes -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
                        .contentType(MediaType.IMAGE_JPEG).body(bytes))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
