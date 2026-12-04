package com.aresa.service;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.aresa.dto.RequestAccountEnforcementRequest;
import com.aresa.dto.RequestAccountEnforcementResponse;
import com.aresa.entity.AccountAction;
import com.aresa.entity.AccountEnforcement;
import com.aresa.entity.EnforcementState;
import com.aresa.entity.OperationLog;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.AccountEnforcementRepository;

import lombok.RequiredArgsConstructor;

/**
 * CT-GOV.RequestAccountEnforcement (mục 13) -> gọi CT-IAM.EnforceAccountAccess
 * (mục 3). GOV lưu AccountEnforcement PENDING TRƯỚC khi gọi IAM (đúng
 * nguyên tắc "lưu operation trước rồi mới gọi Keycloak" áp dụng phía IAM,
 * mình áp tương tự phía caller để có thể đối soát khi mất phản hồi).
 *
 * GAP: đường REST cụ thể của CT-IAM.EnforceAccountAccess CHƯA được xác
 * nhận (contract chỉ mô tả RPC-level input/output, chưa map path REST
 * thật) — path bên dưới là giả định, cần người phụ trách IAM xác nhận
 * trước khi tích hợp thật. Nếu gọi lỗi/timeout, enforcement giữ PENDING,
 * không throw ra ngoài — đúng "Command có thể đã commit; query operation
 * và giữ cùng key" ở mục 2.
 */
@Service
@RequiredArgsConstructor
public class AccountEnforcementService {

    private final AccountEnforcementRepository accountEnforcementRepository;
    private final IdempotencyService idempotencyService;
    private final RestTemplate restTemplate;

    @Value("${iam.service.base-url:http://localhost:8087}")
    private String iamServiceBaseUrl;

    /**
     * KHÔNG @Transactional: không giữ transaction DB trong lúc gọi HTTP sang IAM. Mỗi bước (begin, lưu PENDING,
     * cập nhật APPLIED, commit/abort) là một transaction ngắn của repository/IdempotencyService.
     */
    public RequestAccountEnforcementResponse request(UUID accountId, RequestAccountEnforcementRequest request) {
        Optional<OperationLog> existingLog = idempotencyService.begin(request.getCommandContext());
        if (existingLog.isPresent()) {
            return replay(existingLog.get());
        }

        AccountAction action;
        try {
            action = parseAction(request.getAction());
        } catch (BadRequestException ex) {
            idempotencyService.abort(request.getCommandContext().getOperationId(), "VALIDATION_ERROR");
            throw ex;
        }
        if (action == AccountAction.LOCK) {
            String reason = request.getReason();
            if (reason == null || reason.isBlank() || reason.length() > 500) {
                idempotencyService.abort(request.getCommandContext().getOperationId(), "VALIDATION_ERROR");
                throw new BadRequestException("reason bắt buộc 1-500 ký tự khi action=LOCK");
            }
        }

        long expectedVersion;
        try {
            expectedVersion = parseVersion(request.getExpectedVersion());
        } catch (BadRequestException ex) {
            idempotencyService.abort(request.getCommandContext().getOperationId(), "VALIDATION_ERROR");
            throw ex;
        }

        AccountEnforcement enforcement = new AccountEnforcement();
        enforcement.setAccountId(accountId);
        enforcement.setAction(action);
        enforcement.setReason(request.getReason());
        enforcement.setExpectedVersion(expectedVersion);
        enforcement.setState(EnforcementState.PENDING);
        enforcement.setEnforcementOperationId(request.getCommandContext().getOperationId());
        enforcement.setDecidedBy(UUID.fromString("00000000-0000-0000-0000-000000000000")); // TODO: principal thật khi có IAM auth
        AccountEnforcement saved = accountEnforcementRepository.save(enforcement);

        callIamEnforceAccountAccess(saved);

        idempotencyService.commit(request.getCommandContext().getOperationId(), saved.getId().toString());

        return RequestAccountEnforcementResponse.builder()
                .decisionId(saved.getId())
                .enforcementOperationId(saved.getEnforcementOperationId())
                .state(saved.getState().name())
                .build();
    }

    private void callIamEnforceAccountAccess(AccountEnforcement enforcement) {
        try {
            Map<String, Object> body = Map.of(
                    "decisionId", enforcement.getId().toString(),
                    "targetUserId", enforcement.getAccountId().toString(),
                    "action", enforcement.getAction().name(),
                    "expectedVersion", String.valueOf(enforcement.getExpectedVersion()),
                    "reason", enforcement.getReason() == null ? "" : enforcement.getReason());

            // GIẢ ĐỊNH path REST — chưa xác nhận với chủ IAM.
            restTemplate.postForEntity(iamServiceBaseUrl + "/internal/v1/iam/enforcement", body, Map.class);

            enforcement.setState(EnforcementState.APPLIED);
            enforcement.setAppliedAt(OffsetDateTime.now());
            accountEnforcementRepository.save(enforcement);
        } catch (RestClientException ex) {
            // Không throw: enforcement giữ PENDING, đối soát lại sau qua GetOperationStatus/IAM.GetOperationStatus.
        }
    }

    private RequestAccountEnforcementResponse replay(OperationLog log) {
        if (log.getResourceId() == null) {
            throw new ConflictException("Operation trước đó chưa hoàn tất hoặc đã thất bại (state="
                    + log.getState() + "); hãy tra GetOperationStatus hoặc dùng idempotencyKey mới");
        }
        AccountEnforcement enforcement = accountEnforcementRepository.findById(UUID.fromString(log.getResourceId()))
                .orElseThrow(() -> new ResourceNotFoundException("OperationLog trỏ tới enforcement không tồn tại"));
        return RequestAccountEnforcementResponse.builder()
                .decisionId(enforcement.getId())
                .enforcementOperationId(enforcement.getEnforcementOperationId())
                .state(enforcement.getState().name())
                .build();
    }

    private long parseVersion(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("expectedVersion phải là số nguyên dạng chuỗi");
        }
    }

    private AccountAction parseAction(String raw) {
        try {
            return AccountAction.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("action không hợp lệ, chỉ nhận LOCK hoặc UNLOCK");
        }
    }
}
