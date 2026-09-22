package com.aresa.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.aresa.dto.PostResponse;
import com.aresa.dto.RelationshipResponse;
import com.aresa.entity.AudienceType;
import com.aresa.entity.PostState;
import com.aresa.repository.HiddenPostRepository;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.PostRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FeedService {

    private final PostRepository postRepository;

    private final PostAudienceRepository audienceRepository;

    private final HiddenPostRepository hiddenPostRepository;

    private final NetworkClientService networkClientService;

    public List<PostResponse> getFeed(
            String userId) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        return postRepository
                .findByStateOrderByCreatedAtDesc(
                        PostState.PUBLISHED
                )
                .stream()

                // Bỏ các bài mà user đã ẩn.
                .filter(post ->
                        !hiddenPostRepository
                                .existsByUserIdAndPostId(
                                        userId,
                                        post.getId()
                                )
                )

                // Kiểm tra quyền xem bài.
                .filter(post -> {

                    // Tác giả luôn xem được bài của mình.
                    if (post.getAuthorId()
                            .equals(userId)) {
                        return true;
                    }

                    AudienceType audience =
                            audienceRepository
                                    .findByPostId(
                                            post.getId()
                                    )
                                    .map(a ->
                                            a.getAudienceType()
                                    )
                                    .orElse(
                                            AudienceType.PUBLIC
                                    );

                    // PUBLIC: mọi người xem được.
                    if (audience
                            == AudienceType.PUBLIC) {

                        // Vẫn kiểm tra block.
                        RelationshipResponse relationship =
                                networkClientService
                                        .getRelationship(
                                                userId,
                                                post.getAuthorId()
                                        );

                        return !relationship.blocked();
                    }

                    // SELF: chỉ tác giả được xem.
                    if (audience
                            == AudienceType.SELF) {

                        return false;
                    }

                    // CONNECTIONS:
                    // phải có connection và không bị block.
                    if (audience
                            == AudienceType.CONNECTIONS) {

                        RelationshipResponse relationship =
                                networkClientService
                                        .getRelationship(
                                                userId,
                                                post.getAuthorId()
                                        );

                        return relationship.connected()
                                && !relationship.blocked();
                    }

                    return false;
                })

                // Chuyển Entity thành DTO.
                .map(post -> {

                    AudienceType audience =
                            audienceRepository
                                    .findByPostId(
                                            post.getId()
                                    )
                                    .map(a ->
                                            a.getAudienceType()
                                    )
                                    .orElse(
                                            AudienceType.PUBLIC
                                    );

                    return PostResponse.from(
                            post,
                            audience
                    );
                })

                .toList();
    }
}