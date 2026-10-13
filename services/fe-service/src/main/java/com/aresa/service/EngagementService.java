package com.aresa.service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.List;
import java.util.Set;
import com.aresa.common.Cursor;
import com.aresa.dto.PostResponse;
import com.aresa.dto.ReactionResponse;
import com.aresa.dto.RelationshipResponse;
import com.aresa.dto.SavedPostItem;
import com.aresa.dto.SavedPostPageResponse;
import com.aresa.dto.SavedStateResponse;
import com.aresa.entity.Post;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.RepostReferenceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.entity.HiddenPost;
import com.aresa.entity.Reaction;
import com.aresa.entity.ReactionType;
import com.aresa.entity.SavedPost;
import com.aresa.exception.BadRequestException;
import com.aresa.repository.HiddenPostRepository;
import com.aresa.repository.PostRepository;
import com.aresa.repository.ReactionRepository;
import com.aresa.repository.SavedPostRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EngagementService {

    private final PostRepository postRepository;
    private final ReactionRepository reactionRepository;
    private final SavedPostRepository savedPostRepository;
    private final HiddenPostRepository hiddenPostRepository;
    private final PostAccessService accessService;
    private final PostAudienceRepository audienceRepository;
    private final RepostReferenceRepository repostRepository;
    private final NetworkClientService network;

    @Transactional
    public ReactionResponse react(
            String userId,
            String postId,
            ReactionType type) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                postId,
                "postId không được null"
        );

        Objects.requireNonNull(
                type,
                "reactionType không được null"
        );

        accessService.assertCanInteract(userId, postId);

        Reaction reaction = reactionRepository
                .findByPostIdAndUserId(
                        postId,
                        userId
                )
                .orElseGet(() -> {

                    Reaction newReaction =
                            new Reaction();

                    newReaction.setPostId(postId);
                    newReaction.setUserId(userId);

                    return newReaction;
                });

        // Desired state: PUT cùng loại là no-op, đổi loại thay bản ghi hiện hành (tối đa một reaction).
        reaction.setReactionType(type);
        reactionRepository.saveAndFlush(
                Objects.requireNonNull(reaction)
        );
        return new ReactionResponse(postId, type, reactionCounts(postId));
    }

    private Map<ReactionType, Long> reactionCounts(String postId) {
        Map<ReactionType, Long> counts = new EnumMap<>(ReactionType.class);
        for (ReactionType t : ReactionType.values()) {
            counts.put(t, reactionRepository.countByPostIdAndReactionType(postId, t));
        }
        return counts;
    }

    @Transactional
    public void removeReaction(
            String userId,
            String postId) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                postId,
                "postId không được null"
        );

        // DELETE là desired state: chưa có reaction thì không làm gì, retry không "gỡ ngược".
        reactionRepository.findByPostIdAndUserId(postId, userId)
                .ifPresent(reactionRepository::delete);
    }

    @Transactional
    public SavedStateResponse savePost(
            String userId,
            String postId) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                postId,
                "postId không được null"
        );

        accessService.assertCanInteract(userId, postId);

        // PUT desired state: lưu lặp lại không toggle, không lỗi (SFS-FE-10-AC03).
        if (!savedPostRepository.existsByUserIdAndPostId(userId, postId)) {
            SavedPost saved = new SavedPost();

            saved.setUserId(userId);
            saved.setPostId(postId);

            savedPostRepository.save(
                    Objects.requireNonNull(saved)
            );
        }
        return new SavedStateResponse(postId, true);
    }

    @Transactional
    public SavedStateResponse unsavePost(
            String userId,
            String postId) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                postId,
                "postId không được null"
        );

        // Chỉ cần ownership của bookmark: gỡ được cả mục đã mất quyền xem; gỡ lặp lại là no-op.
        savedPostRepository.findByUserIdAndPostId(userId, postId)
                .ifPresent(savedPostRepository::delete);
        return new SavedStateResponse(postId, false);
    }

    @Transactional
    public HiddenPost hidePost(
            String userId,
            String postId,
            String reason) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                postId,
                "postId không được null"
        );

        accessService.assertCanView(userId, postId);

        HiddenPost hidden =
                hiddenPostRepository
                        .findByUserIdAndPostId(
                                userId,
                                postId
                        )
                        .orElseGet(HiddenPost::new);

        hidden.setUserId(userId);
        hidden.setPostId(postId);
        hidden.setReason(reason);

        return hiddenPostRepository.save(
                Objects.requireNonNull(hidden)
        );
    }

    /**
     * UC-FE-09: bài còn quyền xem trả đầy đủ; bài đã xóa/mất quyền vẫn có placeholder (không tự xóa
     * bookmark, không lộ tác giả/nội dung). Quyền kiểm tại owner bằng NET facts theo lô.
     */
    public SavedPostPageResponse getSavedPosts(String userId, String cursor, int size) {
        Objects.requireNonNull(userId, "userId không được null");
        if (userId.isBlank()) throw new BadRequestException("Thiếu người xem");
        if (size < 1 || size > 50) {
            throw new BadRequestException("size phải nằm trong [1, 50]");
        }
        Cursor decoded = Cursor.decode(cursor);
        List<SavedPost> window = savedPostRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .sorted(java.util.Comparator.comparing(SavedPost::getCreatedAt)
                        .thenComparing(SavedPost::getId).reversed())
                .filter(sp -> decoded == null || decoded.isAfter(sp.getCreatedAt(), sp.getId()))
                .limit((long) size + 1)
                .toList();
        boolean more = window.size() > size;
        List<SavedPost> page = more ? window.subList(0, size) : window;

        List<String> postIds = page.stream().map(SavedPost::getPostId).toList();
        Map<String, Post> loaded = new java.util.HashMap<>();
        postRepository.findAllById(postIds).forEach(p -> loaded.put(p.getId(), p));
        Set<String> authors = new LinkedHashSet<>();
        for (Post p : loaded.values()) {
            if (!userId.equals(p.getAuthorId())) authors.add(p.getAuthorId());
        }
        // Một lần gọi NET cho cả trang; NET lỗi → 503, không lộ nội dung (fail-closed).
        Map<String, RelationshipResponse> facts = network.getRelationships(userId, authors);

        List<SavedPostItem> items = new ArrayList<>();
        for (SavedPost saved : page) {
            Post post = loaded.get(saved.getPostId());
            PostResponse visible = null;
            if (post != null && accessService.canView(userId, saved.getPostId(), facts)) {
                var audience = audienceRepository.findByPostId(post.getId());
                if (audience.isPresent()) {
                    String sourceId = repostRepository.findByRepostPostId(post.getId())
                            .map(reference -> reference.getSourcePostId()).orElse(null);
                    visible = PostResponse.from(post, audience.get().getAudienceType(), sourceId);
                }
            }
            items.add(new SavedPostItem(saved.getPostId(), saved.getCreatedAt(),
                    visible != null, visible));
        }
        String next = more
                ? Cursor.encode(page.get(page.size() - 1).getCreatedAt(), page.get(page.size() - 1).getId())
                : null;
        return new SavedPostPageResponse(items, next);
    }
}
