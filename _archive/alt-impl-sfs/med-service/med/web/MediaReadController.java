package com.aresa.med.web;

import com.aresa.med.common.Principal;
import com.aresa.med.service.ReadService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaReadController {
    private final ReadService service;

    @GetMapping("/usages/{usageId}/content")
    public ResponseEntity<InputStreamResource> content(@RequestHeader("X-User-Id") String uid,
                                                       @PathVariable UUID usageId) {
        ReadService.ReadResult r = service.open(Principal.of(uid), usageId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(r.file().getFileType().contentType()))
                .contentLength(r.file().getSizeBytes())
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "no-store")
                .header("Content-Disposition", "attachment")
                .body(new InputStreamResource(r.stream()));
    }
}
