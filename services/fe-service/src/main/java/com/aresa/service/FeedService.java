package com.aresa.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;
import com.aresa.dto.RelationshipResponse;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import com.aresa.dto.FeedPageResponse;
import com.aresa.dto.PostResponse;
import com.aresa.entity.Post;
import com.aresa.entity.PostState;
import com.aresa.exception.BadRequestException;
import com.aresa.repository.HiddenPostRepository;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.PostRepository;
import com.aresa.repository.RepostReferenceRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FeedService {
    private final PostRepository posts;
    private final PostAudienceRepository audiences;
    private final HiddenPostRepository hiddenPosts;
    private final RepostReferenceRepository reposts;
    private final PostAccessService access;
    private final NetworkClientService network;

    // Route cũ: trả một danh sách tối đa 50 bài để tránh đọc toàn bộ bảng.
    public List<PostResponse> getFeed(String userId) {
        return getFeedPage(userId, null, 50).items();
    }

    // Stable keyset cursor: base64url("LocalDateTime|postId").
    // Có thể trả ít bài hơn size nếu user ẩn nhiều bài; hasMore = còn bản ghi chưa quét.
    public FeedPageResponse getFeedPage(String userId, String cursor, int size) {
        Objects.requireNonNull(userId, "userId không được null");
        if (userId.isBlank()) throw new BadRequestException("Thiếu người xem");
        if (size < 1 || size > 50) {
            throw new BadRequestException("size phải nằm trong [1, 50]");
        }
        LocalDateTime at = null;
        String id = null;
        if (cursor != null && !cursor.isBlank()) {
            try {
                String[] bits = new String(Base64.getUrlDecoder().decode(cursor),
                        StandardCharsets.UTF_8).split("\\|", -1);
                if (bits.length != 2 || bits[1].isBlank()) throw new IllegalArgumentException();
                at = LocalDateTime.parse(bits[0]);
                id = bits[1];
            } catch (RuntimeException ex) {
                throw new BadRequestException("cursor không hợp lệ");
            }
        }
        List<PostResponse> results = new ArrayList<>();
        int scanned = 0;
        final int maxScan = 500;
        boolean hasMore = false;
        LocalDateTime lastAt = at;
        String lastId = id;
        while (scanned < maxScan && results.size() < size) {
            int batchSize = Math.min(100, maxScan - scanned);
            List<Post> batch = posts.findFeedBatch(PostState.PUBLISHED,
                    lastAt, lastId, PageRequest.of(0, batchSize));
            if (batch.isEmpty()) { hasMore = false; break; }
            Set<String> authors = new LinkedHashSet<>();
            for (Post post : batch) {
                if (!userId.equals(post.getAuthorId())) authors.add(post.getAuthorId());
            }
            Map<String, RelationshipResponse> facts = network.getRelationships(userId, authors);
            int index = 0;
            for (Post post : batch) {
                index++;
                scanned++;
                lastAt = post.getCreatedAt();
                lastId = post.getId();
                if (isFeedSource(userId, post, facts)
                        && !hiddenPosts.existsByUserIdAndPostId(userId, post.getId())
                        && access.canView(userId, post.getId(), facts)) {
                    // Không hạ quyền mặc định về PUBLIC khi thiếu audience.
                    var audience = audiences.findByPostId(post.getId()).orElseThrow();
                    String source = reposts.findByRepostPostId(post.getId())
                            .map(reference -> reference.getSourcePostId()).orElse(null);
                    results.add(PostResponse.from(post, audience.getAudienceType(), source));
                }
                if (results.size() == size || scanned == maxScan) break;
            }
            hasMore = (index < batch.size()) || (batch.size() == batchSize);
            if (results.size() == size || scanned == maxScan || batch.size() < batchSize) {
                break;
            }
        }
        String nextCursor = hasMore && lastAt != null ? Base64.getUrlEncoder().withoutPadding()
                .encodeToString((lastAt + "|" + lastId).getBytes(StandardCharsets.UTF_8)) : null;
        return new FeedPageResponse(results, nextCursor, hasMore);
    }

    private boolean isFeedSource(String viewerId, Post post,
                                 Map<String, RelationshipResponse> facts) {
        if (viewerId.equals(post.getAuthorId())) return true;
        RelationshipResponse relation = facts.get(post.getAuthorId());
        return relation != null && !relation.blocked()
                && (relation.connected() || relation.following());
    }
}
