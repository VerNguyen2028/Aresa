package com.aresa.adapter.inbound.http;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.core.model.Conversation;
import com.aresa.core.model.MessageRequest;
import com.aresa.core.model.Participant;
import com.aresa.core.port.in.ConversationPolicyUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

/**
 * Yêu cầu nhắn tin + preference/archive + handoff bot→người.
 * Nghiệp vụ chính: accept mở quyền nguyên tử, handoff tăng modeVersion trước side-effect.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Conversation policy", description = "Request, preference, handoff")
public class PolicyController {

    private final ConversationPolicyUseCase policy;
    private final Scheduler jpaScheduler;

    /** Gửi yêu cầu nhắn tin khi chưa được nhắn trực tiếp (SFS-MSG-MSG-07). */
    @PostMapping("/message-requests")
    @Operation(summary = "Gửi request nhắn tin: block thì chặn, pending cũ trả lại ID, chưa mở quyền gửi")
    public Mono<ResponseEntity<ApiResponse<MessageRequest>>> create(
            @RequestHeader("X-Account-Id") UUID fromId,
            @RequestBody Map<String, String> body) {
        UUID toId = UUID.fromString(body.get("toId"));
        return Mono.fromCallable(() -> policy.createRequest(fromId, toId, body.get("intro")))
                .subscribeOn(jpaScheduler)
                .map(r -> ResponseEntity.ok(ApiResponse.created(r)));
    }

    /** Danh sách request chờ của mình (SFS-MSG-MSG-09). */
    @GetMapping("/message-requests/pending")
    @Operation(summary = "Xem request chờ nhận")
    public Mono<ResponseEntity<ApiResponse<List<MessageRequest>>>> pending(
            @RequestHeader("X-Account-Id") UUID readerId) {
        return Mono.fromCallable(() -> policy.pendingFor(readerId))
                .subscribeOn(jpaScheduler)
                .map(list -> ResponseEntity.ok(ApiResponse.ok(list)));
    }

    /** Accept/reject request, accept mở hội thoại (SFS-MSG-MSG-09). */
    @PostMapping("/message-requests/{id}/decision")
    @Operation(summary = "Xử lý request: chỉ người nhận, reject không lộ lý do cho người gửi")
    public Mono<ResponseEntity<ApiResponse<MessageRequest>>> decide(
            @RequestHeader("X-Account-Id") UUID readerId,
            @PathVariable("id") UUID requestId,
            @RequestBody Map<String, Object> body) {
        boolean accept = Boolean.parseBoolean(String.valueOf(body.getOrDefault("accept", "false")));
        return Mono.fromCallable(() -> policy.decide(readerId, requestId, accept))
                .subscribeOn(jpaScheduler)
                .map(r -> ResponseEntity.ok(ApiResponse.ok(r)));
    }

    /** Đọc/tắt thông báo + archive per-user (SFS-MSG-MSG-05/06). */
    @PostMapping("/conversations/{id}/preferences")
    @Operation(summary = "Preference hội thoại: mute không chặn nhận, unread không rút receipt, archive per-user")
    public Mono<ResponseEntity<ApiResponse<Participant>>> preferences(
            @RequestHeader("X-Account-Id") UUID readerId,
            @PathVariable("id") UUID conversationId,
            @RequestBody Map<String, Object> body) {
        Boolean muted = body.get("muted") == null ? null : Boolean.valueOf(body.get("muted").toString());
        Boolean archived = body.get("archived") == null ? null : Boolean.valueOf(body.get("archived").toString());
        Boolean unread = body.get("unreadReminder") == null ? null : Boolean.valueOf(body.get("unreadReminder").toString());
        Long seq = body.get("readSeq") == null ? null : Long.valueOf(body.get("readSeq").toString());
        return Mono.fromCallable(() -> policy.updatePreference(readerId, conversationId, muted, archived, unread, seq))
                .subscribeOn(jpaScheduler)
                .map(p -> ResponseEntity.ok(ApiResponse.ok(p)));
    }

    /** Chuyển bot→người chờ (SFS-MSG-AI11). Đổi mode trước tóm tắt/NOT. */
    @PostMapping("/conversations/{id}/handoff")
    @Operation(summary = "Handoff: tăng modeVersion trước side-effect, output bot cũ bị từ chối")
    public Mono<ResponseEntity<ApiResponse<Conversation>>> handoff(
            @PathVariable("id") UUID conversationId,
            @RequestBody Map<String, Object> body) {
        long expected = Long.parseLong(String.valueOf(body.getOrDefault("expectedModeVersion", "0")));
        return Mono.fromCallable(() -> policy.handoff(conversationId, expected))
                .subscribeOn(jpaScheduler)
                .map(c -> ResponseEntity.ok(ApiResponse.ok(c)));
    }

    /** Admin nhận hỗ trợ, chỉ một thắng (SFS-MSG-AI12). */
    @PostMapping("/conversations/{id}/claim")
    @Operation(summary = "Claim hỗ trợ: compare-and-set modeVersion, admin ngoài page không đọc lịch sử")
    public Mono<ResponseEntity<ApiResponse<Conversation>>> claim(
            @PathVariable("id") UUID conversationId,
            @RequestHeader("X-Account-Id") UUID adminId,
            @RequestBody Map<String, Object> body) {
        long expected = Long.parseLong(String.valueOf(body.getOrDefault("expectedModeVersion", "0")));
        return Mono.fromCallable(() -> policy.claim(conversationId, adminId, expected))
                .subscribeOn(jpaScheduler)
                .map(c -> ResponseEntity.ok(ApiResponse.ok(c)));
    }

    /** Trả hội thoại về bot, tăng version chống output cũ xen vào (SFS-MSG-AI12). */
    @PostMapping("/conversations/{id}/return-to-bot")
    @Operation(summary = "Trả về bot: cấp version mới, kết quả phiên bot cũ không được commit")
    public Mono<ResponseEntity<ApiResponse<Conversation>>> returnToBot(
            @PathVariable("id") UUID conversationId,
            @RequestBody Map<String, Object> body) {
        long expected = Long.parseLong(String.valueOf(body.getOrDefault("expectedModeVersion", "0")));
        return Mono.fromCallable(() -> policy.returnToBot(conversationId, expected))
                .subscribeOn(jpaScheduler)
                .map(c -> ResponseEntity.ok(ApiResponse.ok(c)));
    }
}
