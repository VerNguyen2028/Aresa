package com.aresa.service;

import java.time.LocalDateTime;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            CreatePostRequest request) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                request,
                "request không được null"
        );
        if (userId.isBlank()) throw new BadRequestException("userId không được để trống");

        Post post = new Post();

        post.setAuthorId(userId);
        post.setBody(request.body());
        post.setEdited(false);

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
    public PostResponse repost(String userId, String sourcePostId, CreateRepostRequest request) {
        Objects.requireNonNull(request, "request không được null");
        accessService.assertCanInteract(userId, sourcePostId);
        publishingGuard.beforePublish();
        Post repost = new Post();
        repost.setAuthorId(userId);
        repost.setBody(request.body() == null ? "" : request.body());
        repost.setEdited(false);
        repost.setState(PostState.PUBLISHED);
        repost.setPublishedAt(LocalDateTime.now());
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

        if (post.getState() == PostState.PUBLISHED) {
            // A prior GOV verdict is invalid whenever content changes.
            publishingGuard.beforePublish();
        }
        post.setBody(request.body());
        // BR-FE-03: nhãn "đã chỉnh sửa" chỉ áp dụng sau khi bài đã đăng, không gắn cho bản nháp.
        if (post.getState() == PostState.PUBLISHED) {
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

    /** Giữ chữ ký cũ cho nơi gọi không truyền expectedVersion. */
    @Transactional
    public void delete(String userId, String postId) {
        delete(userId, postId, null);
    }

    /**
     * UC-FE-05: chỉ tác giả xóa; có thể kiểm expectedVersion. Replay delete là idempotent:
     * bài đã REMOVED thì không phát lại tombstone và không báo lỗi.
     */
    @Transactional
    public void delete(String userId, String postId, Long expectedVersion) {
        Objects.requireNonNull(userId, "userId không được null");

        Post post = findPost(postId);

        if (!post.getAuthorId().equals(userId)) {
            throw new ForbiddenException("Chỉ tác giả mới được xóa bài viết");
        }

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