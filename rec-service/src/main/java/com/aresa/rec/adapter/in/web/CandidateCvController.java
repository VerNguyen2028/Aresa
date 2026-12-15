package com.aresa.rec.adapter.in.web;

import com.aresa.rec.application.CandidateCvService;
import com.aresa.rec.application.port.out.CandidateCvStore.Content;
import com.aresa.rec.application.port.out.CandidateCvStore.FileRef;
import com.aresa.rec.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
import org.springframework.web.util.UriUtils;

@RestController
@RequestMapping("/api/v1")
public class CandidateCvController {
    private final CandidateCvService cvs;

    public CandidateCvController(CandidateCvService cvs) {
        this.cvs = cvs;
    }

    @GetMapping("/me/cvs")
    public List<FileRef> list(@AuthenticationPrincipal Jwt jwt) {
        return cvs.list(JwtActor.from(jwt));
    }

    @PostMapping(value = "/me/cvs", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileRef upload(@AuthenticationPrincipal Jwt jwt, @RequestHeader("X-CV-Name") String name,
                          HttpServletRequest request) throws IOException {
        var actor = JwtActor.from(jwt);
        if (!actor.isMember()) throw new BusinessException(403, "Chức năng lưu CV chỉ dành cho ứng viên.");
        if (request.getContentLengthLong() > CandidateCvService.MAX_FILE_BYTES) {
            throw new BusinessException(413, "Tệp CV vượt quá 5 MB.");
        }
        String filename;
        try {
            filename = UriUtils.decode(name, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException error) {
            throw new BusinessException(400, "Tên tệp CV không hợp lệ.");
        }
        byte[] bytes = request.getInputStream().readNBytes(CandidateCvService.MAX_FILE_BYTES + 1);
        return cvs.upload(actor, filename, bytes);
    }

    @DeleteMapping("/me/cvs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        cvs.remove(JwtActor.from(jwt), id);
    }

    @GetMapping("/me/cvs/{id}/content")
    public ResponseEntity<byte[]> own(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return download(cvs.ownContent(JwtActor.from(jwt), id));
    }

    @GetMapping("/applications/{id}/cv")
    public ResponseEntity<byte[]> application(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return download(cvs.applicationContent(JwtActor.from(jwt), id));
    }

    private static ResponseEntity<byte[]> download(Content cv) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(cv.bytes().length)
                .cacheControl(CacheControl.noStore().cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(cv.file().cvFileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(cv.bytes());
    }
}
