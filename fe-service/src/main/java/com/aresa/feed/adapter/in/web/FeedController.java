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
import java.util.Map;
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

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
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

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public Post create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewPost request) {
        return feed.create(actor(jwt), jwt.getTokenValue(), request.companyId(), request.body(),
                request.imageUrl(), request.imageAlt());
    }

    @PatchMapping("/posts/{id}")
    public Post update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                       @Valid @RequestBody EditPost request) {
        return feed.update(actor(jwt), jwt.getTokenValue(), id, request.body(),
                request.imageUrl(), request.imageAlt());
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

    public record NewPost(UUID companyId, @NotBlank @Size(max = 5000) String body,
                          @Size(max = 2048) String imageUrl, @Size(max = 300) String imageAlt) {}
    public record EditPost(@NotBlank @Size(max = 5000) String body,
                           @Size(max = 2048) String imageUrl, @Size(max = 300) String imageAlt) {}
    public record NewComment(@NotBlank @Size(max = 1000) String body) {}
}
