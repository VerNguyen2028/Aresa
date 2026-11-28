package com.aresa.med.web;

import com.aresa.med.common.Principal;
import com.aresa.med.dto.MedDtos.*;
import com.aresa.med.service.UploadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/media/uploads")
@RequiredArgsConstructor
public class UploadController {
    private final UploadService service;

    @PostMapping
    public ResponseEntity<CreateUploadResponse> create(@RequestHeader("X-User-Id") String uid,
                                                       @Valid @RequestBody CreateUploadRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(Principal.of(uid), body));
    }

    @PutMapping(value = "/{id}/content", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<Void> upload(@RequestHeader("X-User-Id") String uid, @PathVariable UUID id,
                                       HttpServletRequest request) throws IOException {
        service.receive(Principal.of(uid), id, request.getInputStream());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/complete")
    public UploadStatusResponse complete(@RequestHeader("X-User-Id") String uid, @PathVariable UUID id) {
        return service.complete(Principal.of(uid), id);
    }

    @GetMapping("/{id}/status")
    public UploadStatusResponse status(@RequestHeader("X-User-Id") String uid, @PathVariable UUID id) {
        return service.status(Principal.of(uid), id);
    }
}
