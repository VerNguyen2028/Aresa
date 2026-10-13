package com.aresa.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.common.Idempotency;
import com.aresa.dto.CreateCommentRequest;
import com.aresa.dto.UpdateCommentRequest;
import com.aresa.exception.ConflictException;
import com.aresa.entity.Comment;
import com.aresa.entity.CommentState;
import com.aresa.entity.PostState;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.IdempotencyConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.CommentRepository;
import com.aresa.repository.PostRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final PostAccessService accessService;

    @Transactional
    public Comment create(
            String userId,
            String postId,
            CreateCommentRequest request,
            String idempotencyHeader) {

        Objects.requireNonNull(userId, "userId không được null");
        Objects.requireNonNull(postId, "postId không được null");
        Objects.requireNonNull(request, "request không được null");

        // SFS-FE-13-AC03: retry create không trùng. Cùng key khác payload → IDEMPOTENCY_CONFLICT.
        String key = Idempotency.resolveKey(idempotencyHeader, request.clientOperationId());
        String hash = Idempotency.hash("comment", postId, request.parentId(), request.body());
        if (key != null) {
            var existing = commentRepository.findByAuthorIdAndClientOperationId(userId, key);
            if (existing.isPresent()) {
                if (!hash.equals(existing.get().getRequestHash())) {
                    throw new IdempotencyConflictException("Idempotency key đã dùng cho payload khác");
                }
                return existing.get();
            }
        }

        accessService.assertCanInteract(userId, postId);
        var post = postRepository
                .findById(
                        Objects.requireNonNull(postId)
                )
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Không tìm thấy bài viết"
                        )
                );

        if (post.getState() != PostState.PUBLISHED) {
            throw new BadRequestException(
                    "Không thể bình luận bài viết này"
            );
        }

        String parentId = request.parentId();

        if (parentId != null) {

            Comment parent = commentRepository
                    .findById(
                            Objects.requireNonNull(parentId)
                    )
                    .orElseThrow(
                            () -> new ResourceNotFoundException(
                                    "Không tìm thấy comment cha"
                            )
                    );

            if (!parent.getPostId().equals(postId)) {
                throw new BadRequestException(
                        "Comment cha không thuộc bài viết"
                );
            }

            if (parent.getState() == CommentState.REMOVED) {
                throw new BadRequestException(
                        "Không thể trả lời comment đã bị xóa"
                );
            }
        }

        Comment comment = new Comment();

        comment.setPostId(postId);
        comment.setParentId(parentId);
        comment.setAuthorId(userId);
        comment.setBody(request.body());
        comment.setState(CommentState.ACTIVE);
        comment.setClientOperationId(key);
        comment.setRequestHash(key == null ? null : hash);

        return commentRepository.save(
                Objects.requireNonNull(comment)
        );
    }

    public List<Comment> getComments(String userId, String postId) {
        accessService.assertCanView(userId, postId);

        return commentRepository
                .findByPostIdAndStateOrderByCreatedAtAsc(
                        postId,
                        CommentState.ACTIVE
                );
    }

    @Transactional
    public Comment update(String userId, String commentId, UpdateCommentRequest request) {
        Objects.requireNonNull(request, "request không được null");
        Comment comment = commentRepository.findById(Objects.requireNonNull(commentId, "commentId không được null"))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bình luận"));
        if (!userId.equals(comment.getAuthorId())) {
            throw new ForbiddenException("Chỉ tác giả được sửa bình luận");
        }
        if (comment.getState() != CommentState.ACTIVE) {
            throw new ConflictException("Bình luận đã bị xóa");
        }
        if (request.expectedVersion() != null
                && !request.expectedVersion().equals(comment.getVersion())) {
            throw new ConflictException("Phiên bản bình luận đã thay đổi");
        }
        // Tác giả được sửa bình luận của mình khi bài viết vẫn khả dụng.
        accessService.assertCanInteract(userId, comment.getPostId());
        comment.setBody(request.body());
        return commentRepository.save(Objects.requireNonNull(comment));
    }

    @Transactional
    public void delete(
            String userId,
            String commentId) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        Objects.requireNonNull(
                commentId,
                "commentId không được null"
        );

        Comment comment = commentRepository
                .findById(
                        Objects.requireNonNull(commentId)
                )
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Không tìm thấy comment"
                        )
                );

        if (!comment.getAuthorId().equals(userId)) {
            throw new ForbiddenException(
                    "Chỉ tác giả mới được xóa comment"
            );
        }

        // Xóa lặp lại là no-op (desired state), không báo lỗi.
        if (comment.getState() == CommentState.REMOVED) {
            return;
        }

        comment.setState(CommentState.REMOVED);

        commentRepository.save(
                Objects.requireNonNull(comment)
        );
    }
}