package com.aresa.service;

import java.util.Objects;
import java.util.List;
import com.aresa.dto.PostResponse;
import com.aresa.entity.Post;
import com.aresa.entity.PostAudience;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.RepostReferenceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.entity.HiddenPost;
import com.aresa.entity.Reaction;
import com.aresa.entity.ReactionType;
import com.aresa.entity.SavedPost;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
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

    @Transactional
    public Reaction react(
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

        reaction.setReactionType(type);

        return reactionRepository.save(
                Objects.requireNonNull(reaction)
        );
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

        Reaction reaction = reactionRepository
                .findByPostIdAndUserId(
                        postId,
                        userId
                )
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Chưa reaction bài viết"
                        )
                );

        reactionRepository.delete(
                Objects.requireNonNull(reaction)
        );
    }

    @Transactional
    public SavedPost savePost(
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

        if (savedPostRepository
                .existsByUserIdAndPostId(
                        userId,
                        postId
                )) {

            throw new ConflictException(
                    "Bài viết đã được lưu"
            );
        }

        SavedPost saved = new SavedPost();

        saved.setUserId(userId);
        saved.setPostId(postId);

        return savedPostRepository.save(
                Objects.requireNonNull(saved)
        );
    }

    @Transactional
    public void unsavePost(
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

        SavedPost saved = savedPostRepository
                .findByUserIdAndPostId(
                        userId,
                        postId
                )
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Bài viết chưa được lưu"
                        )
                );

        savedPostRepository.delete(
                Objects.requireNonNull(saved)
        );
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

    public List<PostResponse> getSavedPosts(String userId) {
        Objects.requireNonNull(userId, "userId không được null");
        return savedPostRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .filter(saved -> accessService.canView(userId, saved.getPostId()))
                .map(saved -> {
                    Post post = postRepository.findById(Objects.requireNonNull(saved.getPostId(), "savedPost.postId không được null")).orElseThrow();
                    PostAudience audience = audienceRepository.findByPostId(post.getId()).orElseThrow();
                    String sourceId = repostRepository.findByRepostPostId(post.getId())
                            .map(reference -> reference.getSourcePostId()).orElse(null);
                    return PostResponse.from(post, audience.getAudienceType(), sourceId);
                })
                .toList();
    }
}
