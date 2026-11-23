package com.aresa.application.service;

import com.aresa.dto.RelationshipResponse;
import com.aresa.domain.AudienceType;
import com.aresa.domain.Post;
import com.aresa.domain.PostAudience;
import com.aresa.domain.PostState;
import com.aresa.domain.exception.BadRequestException;
import com.aresa.domain.exception.ForbiddenException;
import com.aresa.domain.exception.ResourceNotFoundException;
import com.aresa.application.port.out.PostAudienceStore;
import com.aresa.application.port.out.PostStore;
import com.aresa.application.port.out.RepostReferenceStore;
import com.aresa.application.port.out.RelationshipClient;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import com.aresa.domain.exception.ServiceUnavailableException;
import lombok.RequiredArgsConstructor;

/** SFS UC-FE-07 / contract CT-FE: authorize wrapper AND every source. */
@RequiredArgsConstructor
public class PostAccessService {
    private final PostStore posts;
    private final PostAudienceStore audiences;
    private final RepostReferenceStore reposts;
    private final RelationshipClient network;

    public Post assertCanView(String viewerId, String postId) {
        if (viewerId == null || viewerId.isBlank()) {
            throw new ForbiddenException("Thiếu danh tính người xem");
        }
        return assertCanView(viewerId, postId, Map.of());
    }

    /** Preloaded NET facts belong to this viewer/request only; never persist them. */
    public Post assertCanView(String viewerId, String postId,
                              Map<String, RelationshipResponse> facts) {
        if (viewerId == null || viewerId.isBlank()) {
            throw new ForbiddenException("Thiếu danh tính người xem");
        }
        return assertCanViewRecursive(viewerId, postId, new HashSet<>(), facts);
    }

    private Post assertCanViewRecursive(String viewerId, String postId,
                                       Set<String> visited, Map<String, RelationshipResponse> facts) {
        if (postId == null || !visited.add(postId)) {
            throw new ResourceNotFoundException("Tham chiếu bài đăng lại không hợp lệ");
        }
        Post post = posts.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết"));
        if (post.getState() == PostState.REMOVED) {
            throw new ResourceNotFoundException("Bài viết đã bị gỡ");
        }
        PostAudience audience = audiences.findByPostId(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Thiếu cấu hình quyền xem"));
        AudienceType type = audience.getAudienceType();
        if (type == null) {
            throw new ResourceNotFoundException("Loại quyền xem không hợp lệ");
        }
        if (!viewerId.equals(post.getAuthorId())) {
            if (post.getState() != PostState.PUBLISHED) {
                throw new ResourceNotFoundException("Không tìm thấy bài viết");
            }
            if (type == AudienceType.SELF) {
                throw new ForbiddenException("Bài viết riêng tư");
            }
            // Even PUBLIC needs the live NET block fact; failure is propagated as 503.
            RelationshipResponse relation = facts.containsKey(post.getAuthorId())
                    ? facts.get(post.getAuthorId())
                    : network.getRelationship(viewerId, post.getAuthorId());
            if (relation == null || !post.getAuthorId().equals(relation.targetUserId())) {
                throw new ServiceUnavailableException("NET relationship fact không khớp tác giả");
            }
            if (relation.blocked() || (type == AudienceType.CONNECTIONS && !relation.connected())) {
                throw new ForbiddenException("Không có quyền xem bài viết");
            }
        }
        // Do NOT return the repost wrapper if its source has since lost visibility.
        reposts.findByRepostPostId(postId).ifPresent(ref ->
                assertCanViewRecursive(viewerId, ref.getSourcePostId(), visited, facts));
        return post;
    }

    public Post assertCanInteract(String viewerId, String postId) {
        Post post = assertCanView(viewerId, postId);
        if (post.getState() != PostState.PUBLISHED) {
            throw new BadRequestException("Không thể tương tác với bản nháp");
        }
        return post;
    }

    public boolean canView(String viewerId, String postId,
                           Map<String, RelationshipResponse> facts) {
        try {
            assertCanView(viewerId, postId, facts);
            return true;
        } catch (ForbiddenException | ResourceNotFoundException e) {
            return false;
        }
        // Network availability failures propagate: never disclose on timeout.
    }

    public boolean canView(String viewerId, String postId) {
        try {
            assertCanView(viewerId, postId);
            return true;
        } catch (ForbiddenException | ResourceNotFoundException e) {
            return false;
        }
        // NET timeout/unavailability is intentionally NOT swallowed.
    }
}
