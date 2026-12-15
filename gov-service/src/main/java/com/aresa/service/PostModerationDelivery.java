package com.aresa.service;

import com.aresa.entity.EnforcementState;
import com.aresa.repository.ModerationDecisionRepository;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@ConditionalOnProperty(name = "GOV_POST_MODERATION_ENABLED", havingValue = "true")
public class PostModerationDelivery {
    private static final Logger log = LoggerFactory.getLogger(PostModerationDelivery.class);

    private final ModerationDecisionRepository decisions;
    private final TransactionTemplate transactions;
    private final RestClient feed;
    private final RestClient org;
    private final RestClient not;

    public PostModerationDelivery(ModerationDecisionRepository decisions, TransactionTemplate transactions,
            @Value("${FEED_API_URL:http://127.0.0.1:8084}") String feedUrl,
            @Value("${ORG_API_URL:http://127.0.0.1:8082}") String orgUrl,
            @Value("${NOT_API_URL:http://127.0.0.1:8088}") String notUrl,
            @Value("${GOV_MODERATION_TOKEN:}") String moderationToken,
            @Value("${NOT_EVENT_TOKEN:}") String notificationToken) {
        this.decisions = decisions;
        this.transactions = transactions;
        if (moderationToken.length() < 32 || notificationToken.length() < 32) {
            throw new IllegalStateException("Post moderation requires service tokens for FE, ORG and NOT.");
        }
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(4));
        feed = client(feedUrl, moderationToken, factory);
        org = client(orgUrl, moderationToken, factory);
        not = client(notUrl, notificationToken, factory);
    }

    @Scheduled(fixedDelay = 2000)
    public void dispatch() {
        for (UUID id : decisions.duePostDecisions(OffsetDateTime.now(), PageRequest.of(0, 8))) {
            transactions.executeWithoutResult(status -> apply(id));
        }
    }

    private void apply(UUID id) {
        var decision = decisions.lockDecision(id).orElse(null);
        if (decision == null || decision.getEnforcementState() != EnforcementState.PENDING) return;
        if (decision.getRetryAt() != null && decision.getRetryAt().isAfter(OffsetDateTime.now())) return;

        var postId = decision.getModerationCase().getTargetId();
        boolean direct = decision.isDirectRemoval();
        try {
            var post = feed.get().uri("/internal/moderation/posts/{id}", postId).retrieve().body(Post.class);
            if (post == null || !postId.equals(post.postId())) throw new RestClientException("Invalid post response.");
            var recipient = post.companyId() == null ? post.authorId() : companyOwner(post.companyId());
            if (recipient == null) throw new RestClientException("Invalid recipient.");

            if (direct && !post.removed()) {
                var removed = feed.method(HttpMethod.PUT).uri("/internal/moderation/posts/{id}", postId)
                        .retrieve().body(Post.class);
                if (removed == null || !postId.equals(removed.postId()) || !removed.removed()) {
                    throw new RestClientException("Post removal was not confirmed.");
                }
            }

            String title = direct ? "Quản trị viên đã gỡ bài viết của bạn."
                    : post.removed() ? "Yêu cầu gỡ bài viết. Bài viết đã được gỡ."
                    : "Quản trị viên yêu cầu bạn gỡ bài viết.";
            if (decision.getReason() != null && !decision.getReason().isBlank()) {
                title += " Lý do xử lý: " + decision.getReason();
            }

            not.post().uri("/internal/notifications/ingest")
                    .body(Map.of("eventId", id, "recipientId", recipient, "resourceId", postId, "channel", "INAPP",
                            "eventType", direct ? "ModeratedPostRemoved" : "PostRemovalRequested",
                            "title", notificationTitle(title)))
                    .retrieve().toBodilessEntity();

            decision.setEnforcementState(EnforcementState.APPLIED);
            decision.setAppliedAt(OffsetDateTime.now());
            decision.setRetryAt(null);
        } catch (RestClientResponseException failure) {
            if (failure.getStatusCode().value() == 404 && failure.getResponseBodyAsString()
                    .contains("Không tìm thấy")) {
                decision.setEnforcementState(EnforcementState.FAILED);
                log.warn("Post moderation {} has no post or company owner to notify", id);
            } else retry(decision);
        } catch (RestClientException failure) {
            retry(decision);
        }
    }

    private UUID companyOwner(UUID companyId) {
        var owner = org.get().uri("/internal/moderation/companies/{id}/owner", companyId)
                .retrieve().body(Owner.class);
        return owner == null ? null : owner.accountId();
    }

    private static void retry(com.aresa.entity.ModerationDecision decision) {
        decision.setRetryAt(OffsetDateTime.now().plusSeconds(30));
        log.warn("Post moderation {} remains queued for delivery", decision.getId());
    }

    private static String notificationTitle(String title) {
        if (title.length() <= 500) return title;
        return title.substring(0, Character.isHighSurrogate(title.charAt(499)) ? 499 : 500);
    }

    private static RestClient client(String base, String token, JdkClientHttpRequestFactory factory) {
        return RestClient.builder().baseUrl(base).requestFactory(factory)
                .defaultHeader("X-Service-Token", token).build();
    }

    private record Post(UUID postId, UUID authorId, UUID companyId, boolean removed) {}
    private record Owner(UUID accountId) {}
}
