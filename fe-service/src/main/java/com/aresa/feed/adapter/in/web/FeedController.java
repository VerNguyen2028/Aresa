package com.aresa.feed.adapter.in.web;

import com.aresa.feed.application.FeedService;
import com.aresa.feed.domain.Feed.Comment;
import com.aresa.feed.domain.Feed.Page;
import com.aresa.feed.domain.Feed.Post;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;

@RestController
@RequestMapping("/api/v1")
public class FeedController {
    private final FeedService feed;
    private final JdbcTemplate jdbc;

    public FeedController(FeedService feed, JdbcTemplate jdbc) {
        this.feed = feed;
        this.jdbc = jdbc;
    }

    @GetMapping("/health/ready")
    public Map<String, String> ready() {
        jdbc.queryForObject("SELECT count(*) FROM (SELECT 1 FROM feed_post LIMIT 1) probe", Integer.class);
        return Map.of("status", "UP");
    }

    @GetMapping("/feed")
    public Page<Post> posts(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) UUID companyId,
                            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page) {
        return feed.posts(actor(jwt), companyId, page);
    }

    @GetMapping("/posts/{id}")
    public Post post(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return feed.post(actor(jwt), id);
    }

    @PostMapping(value = "/posts", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Post create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewPost request) {
        return feed.create(actor(jwt), jwt.getTokenValue(), request.companyId(), request.body(), null);
    }

    @PostMapping(value = "/posts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Post createWithImage(@AuthenticationPrincipal Jwt jwt, @Valid @RequestPart("post") NewPost request,
                                @RequestPart("image") MultipartFile file) throws IOException {
        if (request.companyId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần chọn doanh nghiệp để đăng bài kèm ảnh.");
        }
        return feed.create(actor(jwt), jwt.getTokenValue(), request.companyId(), request.body(), PostImageUpload.read(file));
    }

    @GetMapping("/posts/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable UUID id) {
        var image = feed.image(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.contentType()))
                .header("X-Content-Type-Options", "nosniff").body(image.bytes());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail imageTooLarge() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh vượt quá 5 MB.");
    }

    @PatchMapping("/posts/{id}")
    public Post update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                       @Valid @RequestBody EditPost request) {
        return feed.update(actor(jwt), jwt.getTokenValue(), id, request.body());
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        feed.delete(actor(jwt), jwt.getTokenValue(), id);
    }

    @PutMapping("/posts/{id}/reaction")
    public Post reaction(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return feed.react(actor(jwt), jwt.getTokenValue(), id, true);
    }

    @DeleteMapping("/posts/{id}/reaction")
    public Post removeReaction(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return feed.react(actor(jwt), jwt.getTokenValue(), id, false);
    }

    @GetMapping("/posts/{id}/comments")
    public Page<Comment> comments(@PathVariable UUID id,
                                  @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page) {
        return feed.comments(id, page);
    }

    @PostMapping("/posts/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public Comment comment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                           @Valid @RequestBody NewComment request) {
        return feed.comment(actor(jwt), jwt.getTokenValue(), id, request.body());
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ProblemDetail missing() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, "Không tìm thấy bài viết.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail conflict() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Bài viết vừa thay đổi. Vui lòng tải lại.");
    }

    private static UUID actor(Jwt jwt) { return jwt == null ? null : UUID.fromString(jwt.getSubject()); }

    public record NewPost(UUID companyId, @NotBlank @Size(max = 5000) String body) {}
    public record EditPost(@NotBlank @Size(max = 5000) String body) {}
    public record NewComment(@NotBlank @Size(max = 1000) String body) {}
}
