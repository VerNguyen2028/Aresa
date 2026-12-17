package com.aresa.adapter.inbound.http;

import java.util.List;
import java.util.UUID;

import com.aresa.core.model.Conversation;
import com.aresa.adapter.inbound.websocket.MessagingSocketTickets;
import com.aresa.adapter.inbound.websocket.RecruitmentSocketHub;
import com.aresa.adapter.inbound.websocket.RecruitmentSocketHub.ChatMessage;
import com.aresa.core.port.in.MessagingUseCase;
import com.aresa.core.port.out.RecruitmentApplications;
import com.aresa.dto.SendMessageRequest;
import com.aresa.exception.ForbiddenException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class RecruitmentMessagingController {
    private final MessagingUseCase messaging;
    private final RecruitmentApplications applications;
    private final Scheduler jpaScheduler;
    private final JdbcTemplate jdbc;
    private final MessagingSocketTickets tickets;
    private final RecruitmentSocketHub hub;

    @Value("${MSG_WEBSOCKET_URL:ws://127.0.0.1:8085/messaging}")
    private String websocketUrl;

    @GetMapping("/health/ready")
    Mono<Void> ready() {
        return Mono.fromCallable(() -> jdbc.queryForObject("select 1", Integer.class))
                .subscribeOn(jpaScheduler)
                .onErrorMap(error -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MSG chưa kết nối được PostgreSQL."))
                .then();
    }

    @PostMapping("/recruitment/socket-ticket")
    SocketAccess ticket(@AuthenticationPrincipal Jwt jwt, @RequestHeader(HttpHeaders.ORIGIN) String origin) {
        return new SocketAccess(websocketUrl, tickets.issue(account(jwt), origin, jwt.getExpiresAt()));
    }

    @GetMapping("/recruitment/conversations")
    Mono<List<InboxThread>> inbox(@AuthenticationPrincipal Jwt jwt) {
        UUID account = account(jwt);
        return Mono.fromCallable(() -> messaging.recruitmentInbox(account).stream()
                .map(row -> InboxThread.forAccount(row.conversation(), account, row.previousIds(), row.unreadCount())).toList()).subscribeOn(jpaScheduler);
    }

    @PostMapping("/recruitment/conversations")
    Mono<Conversation> open(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody OpenRequest request) {
        UUID actor = account(jwt);
        var roles = jwt.getClaimAsStringList("roles");
        boolean recruiter = roles != null && roles.stream().anyMatch(role ->
                role.equalsIgnoreCase("company") || role.equalsIgnoreCase("employer"));
        return Mono.fromCallable(() -> {
            if (recruiter) {
                var application = applications.forRecruiter(request.applicationId(), jwt.getTokenValue());
                return openThread(actor, application);
            }
            var contact = applications.forCandidate(request.applicationId(), jwt.getTokenValue());
            if (!actor.equals(contact.application().candidateId())) {
                throw new ForbiddenException("Bạn không có quyền nhắn tin từ hồ sơ này.");
            }
            return openThread(contact.recruiterId(), contact.application());
        }).subscribeOn(jpaScheduler);
    }

    private Conversation openThread(UUID recruiter, RecruitmentApplications.Application application) {
        var conversation = messaging.openRecruitment(recruiter, application);
        hub.inboxChanged(messaging.recruitmentRecipients(recruiter, conversation.getId()));
        return conversation;
    }

    @PostMapping("/recruitment/directory-conversations")
    Mono<Conversation> openDirectoryChat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DirectoryRequest request) {
        UUID sender = account(jwt);
        return Mono.fromCallable(() -> {
            var conversation = messaging.openDirectoryChat(sender, request.targetId(), jwt.getTokenValue());
            hub.inboxChanged(List.of(sender, request.targetId()));
            return conversation;
        }).subscribeOn(jpaScheduler);
    }

    @GetMapping("/recruitment/conversations/{id}/messages")
    Mono<List<ChatMessage>> history(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(required = false) Long afterSeq, @RequestParam(required = false) Long beforeSeq) {
        UUID account = account(jwt);
        return Mono.fromCallable(() -> messaging.recruitmentHistory(account, id, afterSeq, beforeSeq).stream()
                        .map(message -> ChatMessage.forAccount(message, account)).toList())
                .subscribeOn(jpaScheduler);
    }

    @PostMapping("/recruitment/conversations/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    Mono<Void> read(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ReadRequest request) {
        UUID account = account(jwt);
        return Mono.fromRunnable(() -> {
            messaging.markRecruitmentRead(account, id, request.sequence());
            hub.inboxChanged(List.of(account));
        }).subscribeOn(jpaScheduler).then();
    }

    @PostMapping("/recruitment/conversations/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    Mono<ChatMessage> send(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody TextRequest text) {
        UUID account = account(jwt);
        var request = new SendMessageRequest();
        request.setClientMessageId(text.clientMessageId());
        request.setBody(text.body().strip());
        return Mono.fromCallable(() -> {
            var message = messaging.sendRecruitmentMessage(account, id, request);
            hub.messageSaved(message, messaging.recruitmentRecipients(account, id));
            return ChatMessage.forAccount(message, account);
        }).subscribeOn(jpaScheduler);
    }

    private static UUID account(Jwt jwt) {
        if (jwt == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return UUID.fromString(jwt.getSubject());
    }

    record OpenRequest(@NotNull UUID applicationId) {}
    record DirectoryRequest(@NotNull UUID targetId) {}

    record InboxThread(UUID id, UUID applicationId, String candidateName, String companyName, String jobTitle,
                       String contactName, List<UUID> previousIds, long unreadCount) {
        static InboxThread forAccount(Conversation thread, UUID account, List<UUID> previousIds, long unreadCount) {
            boolean directory = "DIRECTORY".equals(thread.getType());
            String contactName = directory ? (account.equals(thread.getInitiatorId())
                    ? thread.getRecipientName() : thread.getInitiatorName()) : null;
            return new InboxThread(thread.getId(), thread.getApplicationId(), thread.getCandidateName(),
                    thread.getCompanyName(), directory ? "Liên hệ qua mạng lưới" : thread.getJobTitle(), contactName, previousIds, unreadCount);
        }
    }

    record ReadRequest(@Positive long sequence) {}

    record TextRequest(@NotNull UUID clientMessageId, @NotBlank @Size(max = 4000) String body) {}

    record SocketAccess(String url, String ticket) {}
}
