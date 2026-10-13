package com.aresa.service;

import java.time.LocalDateTime;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.common.Idempotency;
import com.aresa.dto.CreatePostRequest;
import java.util.Map;
import com.aresa.dto.PostResponse;
import com.aresa.dto.UpdatePostRequest;
import com.aresa.entity.AudienceType;
import com.aresa.entity.Post;
import com.aresa.entity.PostAudience;
import com.aresa.entity.PostState;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.IdempotencyConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.PostRepository;
import com.aresa.repository.RepostReferenceRepository;
import com.aresa.entity.RepostReference;
import com.aresa.dto.CreateRepostRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final PostAudienceRepository audienceRepository;
    private final PostAccessService accessService;
    private final RepostReferenceRepository repostRepository;
    private final PublishingGuard publishingGuard;
    private final OutboxWriter outbox;

    @Transactional
    public PostResponse create(
            String userId,
            CreatePostRequest request,
            String idempotencyHeader) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                request,
                "request không được null"
        );
        if (userId.isBlank()) throw new BadRequestException("userId không được để trống");

        // BR-FE-01 / SFS-FE-01-AC03: retry cùng key trả lại bài cũ, không tạo bài trùng.
        String key = Idempotency.resolveKey(idempotencyHeader, request.clientOperationId());
        String hash = Idempotency.hash("create", request.body(), request.audience(), request.draft());
        if (key != null) {
            var existing = postRepository.findByAuthorIdAndClientOperationId(userId, key);
            if (existing.isPresent()) {
                return replay(existing.get(), hash);
            }
        }

        Post post = new Post();

        post.setAuthorId(userId);
        post.setBody(request.body());
        post.setEdited(false);
        post.setClientOperationId(key);
        post.setRequestHash(key == null ? null : hash);

        if (request.draft()) {
            post.setState(PostState.DRAFT);
        } else {
            publishingGuard.beforePublish();
            post.setState(PostState.PUBLISHED);
            post.setPublishedAt(
                    LocalDateTime.now()
            );
        }

        post = postRepository.save(
                Objects.requireNonNull(post)
        );

        PostAudience audience =
                new PostAudience();

        audience.setPostId(post.getId());
        audience.setAudienceType(
                request.audience()
        );

        audience = audienceRepository.save(
                Objects.requireNonNull(audience)
        );

        return PostResponse.from(
                post,
                audience.getAudienceType()
        );
    }

    /** Dựng lại kết quả của lần gọi đầu; khác payload thì IDEMPOTENCY_CONFLICT. */
    private PostResponse replay(Post existing, String hash) {
        if (!hash.equals(existing.getRequestHash())) {
            throw new IdempotencyConflictException("Idempotency key đã dùng cho payload khác");
        }
        AudienceType audience = audienceRepository.findByPostId(existing.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Thiếu cấu hình quyền xem"))
                .getAudienceType();
        String sourceId = repostRepository.findByRepostPostId(existing.getId())
                .map(reference -> reference.getSourcePostId()).orElse(null);
        return PostResponse.from(existing, audience, sourceId);
    }

    public PostResponse get(String currentUserId, String postId) {
        Post post = accessService.assertCanView(currentUserId, postId);
        AudienceType audience = audienceRepository.findByPostId(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Thiếu quyền xem bài viết"))
                .getAudienceType();
        String sourceId = repostRepository.findByRepostPostId(postId)
                .map(reference -> reference.getSourcePostId()).orElse(null);
        return PostResponse.from(post, audience, sourceId);
    }

    @Transactional
    public PostResponse repost(String userId, String sourcePostId, CreateRepostRequest request,
                               String idempotencyHeader) {
        Objects.requireNonNull(request, "request không được null");
        String key = Idempotency.resolveKey(idempotencyHeader, request.clientOperationId());
        String body = request.body() == null ? "" : request.body();
        String hash = Idempotency.hash("repost", sourcePostId, body, request.audience());
        if (key != null) {
            var existing = postRepository.findByAuthorIdAndClientOperationId(userId, key);
            if (existing.isPresent()) {
                return replay(existing.get(), hash);
            }
        }
        accessService.assertCanInteract(userId, sourcePostId);
        publishingGuard.beforePublish();
        Post repost = new Post();
        repost.setAuthorId(userId);
        repost.setBody(body);
        repost.setEdited(false);
        repost.setState(PostState.PUBLISHED);
        repost.setPublishedAt(LocalDateTime.now());
        repost.setClientOperationId(key);
        repost.setRequestHash(key == null ? null : hash);
        repost = postRepository.save(Objects.requireNonNull(repost));

        PostAudience audience = new PostAudience();
        audience.setPostId(repost.getId());
        audience.setAudienceType(request.audience());
        audienceRepository.save(Objects.requireNonNull(audience));

        RepostReference reference = new RepostReference();
        reference.setRepostPostId(repost.getId());
        reference.setSourcePostId(sourcePostId);
        repostRepository.save(Objects.requireNonNull(reference));
        return PostResponse.from(repost, request.audience(), sourcePostId);
    }

    @Transactional
    public PostResponse update(
            String userId,
            String postId,
            UpdatePostRequest request) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                request,
                "request không được null"
        );

        Post post = findPost(postId);

        if (!post.getAuthorId().equals(userId)) {
            throw new ForbiddenException(
                    "Chỉ tác giả mới được sửa bài viết"
            );
        }

        if (post.getState() == PostState.REMOVED) {
            throw new ConflictException(
                    "Bài viết đã bị xóa"
            );
        }

        if (request.expectedVersion() != null
                &&
                !request.expectedVersion()
                        .equals(post.getVersion())) {

            throw new ConflictException(
                    "Version bài viết đã thay đổi"
            );
        }

        boolean wasPublished = post.getState() == PostState.PUBLISHED;
        if (wasPublished) {
            // A prior GOV verdict is invalid whenever content changes.
            publishingGuard.beforePublish();
        } else if (Boolean.TRUE.equals(request.publish())) {
            // UC-FE-01: xuất bản bản nháp; kiểm tra chính sách lại với nội dung hiện tại (BR-FE-04).
            publishingGuard.beforePublish();
            post.setState(PostState.PUBLISHED);
            post.setPublishedAt(LocalDateTime.now());
        }
        post.setBody(request.body());
        // BR-FE-03: nhãn "đã chỉnh sửa" chỉ áp dụng cho bài đã đăng; sửa nháp/xuất bản lần đầu thì không.
        if (wasPublished) {
            post.setEdited(true);
        }

        post = postRepository.save(
                Objects.requireNonNull(post)
        );

        PostAudience audience =
                audienceRepository
                        .findByPostId(postId)
                        .orElseThrow(
                                () ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy audience của bài viết"
                                )
                        );

        audience.setAudienceType(
                request.audience()
        );

        audience = audienceRepository.save(
                Objects.requireNonNull(audience)
        );

        return PostResponse.from(
                post,
                audience.getAudienceType()
        );
    }

    @Transactional
    public void delete(
            String userId,
            String postId,
            Long expectedVersion) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Post post = findPost(postId);

        if (!post.getAuthorId().equals(userId)) {
            throw new ForbiddenException(
                    "Chỉ tác giả mới được xóa bài viết"
            );
        }

        // SFS-FE-05-AC03: replay delete là idempotent; không phát lại PostRemoved.
        if (post.getState() == PostState.REMOVED) {
            return;
        }

        if (expectedVersion != null && !expectedVersion.equals(post.getVersion())) {
            throw new ConflictException("Version bài viết đã thay đổi");
        }

        post.setState(PostState.REMOVED);
        post = postRepository.saveAndFlush(post);
        // E10: tombstone is committed in the same FE transaction as this outbox row.
        // JPA's initial @Version is 0; the envelope requires strictly positive V.
        outbox.append("PostRemoved", "feed.post.removed.v1", post.getId(),
                Math.max(1L, post.getVersion()), post.getId(), Map.of(
                    "postId", post.getId(),
                    "postVersion", Long.toString(Math.max(1L, post.getVersion())),
                    "removedAt", java.time.Instant.now().toString(),
                    "tombstone", true));
    }

    private Post findPost(
            String postId) {

        return postRepository
                .findById(
                        Objects.requireNonNull(
                                postId,
                                "postId không được null"
                        )
                )
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Không tìm thấy bài viết"
                        )
                );
    }
}