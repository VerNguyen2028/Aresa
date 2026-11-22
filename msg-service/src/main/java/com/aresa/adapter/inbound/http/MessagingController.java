package com.aresa.adapter.inbound.http;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CreateConversationRequest;
import com.aresa.dto.SendMessageRequest;
import com.aresa.core.model.Conversation;
import com.aresa.core.model.Message;
import com.aresa.core.port.in.MessagingUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

/**
 * Hội thoại + tin nhắn MSG trên WebFlux.
 * Nghiệp vụ chính: mọi JPA blocking đều offload qua jpaScheduler, ACK chỉ sau commit.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Messaging", description = "Hội thoại và tin nhắn MSG")
public class MessagingController {

    private final MessagingUseCase messaging;
    private final Scheduler jpaScheduler;

    /** Mở hội thoại trực tiếp/tuyển dụng, tái dùng DM đã có (SFS-MSG-MSG-01/JA11). */
    @PostMapping("/conversations")
    @Operation(summary = "Mở hội thoại: kiểm quyền gửi rồi mở hoặc tái dùng, không tạo trùng cặp DM")
    public Mono<ResponseEntity<ApiResponse<Conversation>>> open(
            @RequestHeader("X-Account-Id") UUID senderId,
            @Valid @RequestBody CreateConversationRequest req) {
        return Mono.fromCallable(() -> messaging.openConversation(senderId, req))
                .subscribeOn(jpaScheduler)
                .map(c -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(c)));
    }

    /** Gửi tin văn bản/link/file, dedupe clientMessageId (SFS-MSG-MSG-02). */
    @PostMapping("/conversations/{id}/messages")
    @Operation(summary = "Gửi tin: kiểm participant/mode, persist + outbox trước ACK, retry cùng key không trùng")
    public Mono<ResponseEntity<ApiResponse<Message>>> send(
            @RequestHeader("X-Account-Id") UUID senderId,
            @PathVariable("id") UUID conversationId,
            @Valid @RequestBody SendMessageRequest req) {
        return Mono.fromCallable(() -> messaging.sendMessage(senderId, conversationId, req))
                .subscribeOn(jpaScheduler)
                .map(m -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(m)));
    }

    /** Đọc lịch sử theo cursor sequence, reconnect resume đúng thứ tự (SFS-MSG-MSG-03). */
    @GetMapping("/conversations/{id}/messages")
    @Operation(summary = "Đọc lịch sử: kiểm participant, trả page theo sequence, chặn file ngoài quyền")
    public Mono<ResponseEntity<ApiResponse<List<Message>>>> history(
            @RequestHeader("X-Account-Id") UUID readerId,
            @PathVariable("id") UUID conversationId,
            @RequestParam(defaultValue = "0") long afterSeq) {
        return Mono.fromCallable(() -> messaging.history(readerId, conversationId, afterSeq))
                .subscribeOn(jpaScheduler)
                .map(list -> ResponseEntity.ok(ApiResponse.ok(list)));
    }

    /** Tìm tin trong phạm vi của mình, không đẩy transcript sang search công khai (SFS-MSG-MSG-04). */
    @GetMapping("/messages/search")
    @Operation(summary = "Tìm tin: giới hạn conversation của mình trước snippet, recall ẩn text cũ")
    public Flux<Message> search(
            @RequestHeader("X-Account-Id") UUID readerId,
            @RequestParam("q") String q) {
        return Mono.fromCallable(() -> messaging.search(readerId, q))
                .subscribeOn(jpaScheduler)
                .flatMapMany(Flux::fromIterable);
    }

    /** Sửa tin của mình trong window cấu hình (SFS-MSG-MSG-10). */
    @PostMapping("/messages/{id}/edit")
    @Operation(summary = "Sửa tin: chỉ tác giả, quá window bị chặn, gắn nhãn edited")
    public Mono<ResponseEntity<ApiResponse<Message>>> edit(
            @RequestHeader("X-Account-Id") UUID senderId,
            @PathVariable("id") UUID messageId,
            @RequestBody java.util.Map<String, String> body) {
        return Mono.fromCallable(() -> messaging.edit(senderId, messageId, body.get("body")))
                .subscribeOn(jpaScheduler)
                .map(m -> ResponseEntity.ok(ApiResponse.ok(m)));
    }

    /** Thu hồi tin, giữ tombstone + sequence (SFS-MSG-MSG-10). */
    @PostMapping("/messages/{id}/recall")
    @Operation(summary = "Thu hồi tin: xóa body/file hiển thị, giữ tombstone, search không hồi sinh")
    public Mono<ResponseEntity<ApiResponse<Message>>> recall(
            @RequestHeader("X-Account-Id") UUID senderId,
            @PathVariable("id") UUID messageId) {
        return Mono.fromCallable(() -> messaging.recall(senderId, messageId))
                .subscribeOn(jpaScheduler)
                .map(m -> ResponseEntity.ok(ApiResponse.ok(m)));
    }
}
