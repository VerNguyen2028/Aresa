package com.aresa.rec.adapter.in.web;

import com.aresa.rec.application.InterviewService;
import com.aresa.rec.application.dto.InterviewInvitation.Details;
import com.aresa.rec.application.port.out.InterviewEvents.CandidateInvitation;
import com.aresa.rec.application.port.out.InterviewEvents.SentInvitation;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class InterviewController {
    private final InterviewService interviews;

    public InterviewController(InterviewService interviews) {
        this.interviews = interviews;
    }

    @GetMapping("/applications/{id}/interview-invitations/latest")
    public ResponseEntity<SentInvitation> latest(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return interviews.latest(id, JwtActor.from(jwt)).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping(value = "/applications/{id}/interview-invitations", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SentInvitation send(@PathVariable UUID id, @RequestHeader("Idempotency-Key") UUID key,
                               @RequestPart("details") Details details, @RequestPart("file") MultipartFile file,
                               @AuthenticationPrincipal Jwt jwt) throws IOException {
        return interviews.send(id, key, details, file.getOriginalFilename(), file.getBytes(), JwtActor.from(jwt));
    }

    @GetMapping("/me/interview-invitations/{id}")
    public CandidateInvitation invitation(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return interviews.invitation(JwtActor.from(jwt), id);
    }

    @GetMapping("/me/interview-invitations/{id}/attachment")
    public ResponseEntity<byte[]> download(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        var file = interviews.letter(JwtActor.from(jwt), id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(file.bytes().length)
                .cacheControl(CacheControl.noStore().cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.filename(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.bytes());
    }
}
