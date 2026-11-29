package com.aresa.config;

import com.aresa.application.port.out.CommentStore;
import com.aresa.application.port.out.HiddenPostStore;
import com.aresa.application.port.out.OutboxPort;
import com.aresa.application.port.out.PostAudienceStore;
import com.aresa.application.port.out.PostStore;
import com.aresa.application.port.out.ReactionStore;
import com.aresa.application.port.out.RelationshipClient;
import com.aresa.application.port.out.RepostReferenceStore;
import com.aresa.application.port.out.SavedPostStore;
import com.aresa.application.service.CommentService;
import com.aresa.application.service.EngagementService;
import com.aresa.application.service.FeedService;
import com.aresa.application.service.PostAccessService;
import com.aresa.application.service.PostService;
import com.aresa.application.service.PublishingGuard;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationServiceConfiguration {
    @Bean
    PostAccessService postAccessService(PostStore posts, PostAudienceStore audiences,
                                        RepostReferenceStore reposts, RelationshipClient relationships) {
        return new PostAccessService(posts, audiences, reposts, relationships);
    }

    @Bean
    FeedService feedService(PostStore posts, PostAudienceStore audiences, HiddenPostStore hiddenPosts,
                            RepostReferenceStore reposts, PostAccessService access,
                            RelationshipClient relationships) {
        return new FeedService(posts, audiences, hiddenPosts, reposts, access, relationships);
    }

    @Bean
    PostService postService(PostStore posts, PostAudienceStore audiences, PostAccessService access,
                            RepostReferenceStore reposts, PublishingGuard guard, OutboxPort outbox) {
        return new PostService(posts, audiences, access, reposts, guard, outbox);
    }

    @Bean
    EngagementService engagementService(PostStore posts, ReactionStore reactions, SavedPostStore savedPosts,
                                        HiddenPostStore hiddenPosts, PostAccessService access,
                                        PostAudienceStore audiences, RepostReferenceStore reposts,
                                        RelationshipClient relationships) {
        return new EngagementService(posts, reactions, savedPosts, hiddenPosts, access,
                audiences, reposts, relationships);
    }

    @Bean
    CommentService commentService(CommentStore comments, PostStore posts, PostAccessService access) {
        return new CommentService(comments, posts, access);
    }

    @Bean
    PublishingGuard publishingGuard(
            @Value("${app.publish.demo-bypass-external-checks:false}") boolean demoBypassExternalChecks) {
        return new PublishingGuard(demoBypassExternalChecks);
    }
}