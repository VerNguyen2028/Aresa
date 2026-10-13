package com.aresa.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.PostResponse;
import com.aresa.dto.SavedPostResponse;
import com.aresa.entity.HiddenPost;
import com.aresa.entity.Post;
import com.aresa.entity.PostAudience;
import com.aresa.entity.Reaction;
import com.aresa.entity.ReactionType;
import com.aresa.entity.SavedPost;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.HiddenPostRepository;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.ReactionRepository;
import com.aresa.repository.RepostReferenceRepository;
import com.aresa.repository.SavedPostRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EngagementService {

    /** Khớp HiddenPost.reason length = 500. */
    static final int MAX_HIDE_REASON = 500;

    private final ReactionRepository reactionRepository;
    private final SavedPostRepository savedPostRepository;
    private final HiddenPostRepository hiddenPostRepository;
    private final PostAccessService accessService;
    private final PostAudienceRepository audienceRepository;
    private final RepostReferenceRepository repostRepository;

    /** UC-FE-12: PUT là trạng thái đích; đổi loại thì thay cảm xúc cũ (A1). */
    @Transactional
    public Reaction react(String userId, String postId, ReactionType type) {
        Objects.requireNonNull(userId, "userId không được null");
        Objects.requireNonNull(postId, "postId không được null");
        Objects.requireNonNull(type, "reactionType không được null");

        accessService.assertCanInteract(userId, postId);

        Reaction reaction = reactionRepository.findByPostIdAndUserId(postId, userId)
                .orElseGet(() -> {
                    Reaction created = new Reaction();
                    created.setPostId(postId);
                    created.setUserId(userId);
                    return created;
                });
        reaction.setReactionType(type);
        return reactionRepository.save(Objects.requireNonNull(reaction));
    }

    /** DELETE là trạng thái đích: chưa có reaction thì không làm gì (retry an toàn). */
    @Transactional
    public void removeReaction(String userId, String postId) {
        Objects.requireNonNull(userId, "userId không được null");
        Objects.requireNonNull(postId, "postId không được null");
        reactionRepository.findByPostIdAndUserId(postId, userId)
                .ifPresent(reactionRepository::delete);
    }

    /** UC-FE-10: PUT idempotent. Đã lưu thì trả bản ghi hiện có, không lỗi 409, không toggle. */
    @Transactional
    public SavedPost savePost(String userId, String postId) {
        Objects.requireNonNull(userId, "userId không được null");
        Objects.requireNonNull(postId, "postId không được null");

        accessService.assertCanInteract(userId, postId);
        var existing = savedPostRepository.findByUserIdAndPostId(userId, postId);
        if (existing.isPresent()) {
            return existing.get();
        }

        SavedPost saved = new SavedPost();
        saved.setUserId(userId);
        saved.setPostId(postId);
        return savedPostRepository.save(Objects.requireNonNull(saved));
    }

    /** DELETE idempotent; bỏ lưu được cả khi bài đã mất quyền xem. */
    @Transactional
    public void unsavePost(String userId, String postId) {
        Objects.requireNonNull(userId, "userId không được null");
        Objects.requireNonNull(postId, "postId không được null");
        savedPostRepository.findByUserIdAndPostId(userId, postId)
                .ifPresent(savedPostRepository::delete);
    }

    /** UC-FE-11: ẩn bài khỏi feed của riêng người dùng (BR-FE-11). */
    @Transactional
    public HiddenPost hidePost(String userId, String postId, String reason) {
        Objects.requireNonNull(userId, "userId không được null");
        Objects.requireNonNull(postId, "postId không được null");
        if (reason != null && reason.length() > MAX_HIDE_REASON) {
            throw new BadRequestException("reason tối đa " + MAX_HIDE_REASON + " ký tự");
        }

        accessService.assertCanView(userId, postId);

        HiddenPost hidden = hiddenPostRepository.findByUserIdAndPostId(userId, postId)
                .orElseGet(HiddenPost::new);
        hidden.setUserId(userId);
        hidden.setPostId(postId);
        hidden.setReason(reason == null || reason.isBlank() ? null : reason);
        return hiddenPostRepository.save(Objects.requireNonNull(hidden));
    }

    /**
     * BR-FE-09: bài không còn truy cập được vẫn hiện trong danh sách kèm placeholder,
     * không tự xóa bookmark. Lỗi phụ thuộc (NET timeout...) vẫn lan ra để fail-closed.
     */
    public List<SavedPostResponse> getSavedPosts(String userId) {
        Objects.requireNonNull(userId, "userId không được null");
        return savedPostRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(saved -> toResponse(userId, saved))
                .toList();
    }

    private SavedPostResponse toResponse(String userId, SavedPost saved) {
        try {
            Post post = accessService.assertCanView(userId, saved.getPostId());
            PostAudience audience = audienceRepository.findByPostId(post.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Thiếu cấu hình quyền xem"));
            String sourceId = repostRepository.findByRepostPostId(post.getId())
                    .map(reference -> reference.getSourcePostId()).orElse(null);
            return SavedPostResponse.available(saved,
                    PostResponse.from(post, audience.getAudienceType(), sourceId));
        } catch (ForbiddenException | ResourceNotFoundException unavailable) {
            return SavedPostResponse.unavailable(saved);
        }
    }
}
