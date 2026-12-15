package com.aresa.iam_service.service;

import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.repository.AdminAccountRepository;
import com.aresa.iam_service.repository.AdminAccountRepository.ManagedAccount;
import com.aresa.iam_service.repository.SessionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAccountService {
    public static final int PAGE_SIZE = 20;
    public enum Action { LOCK, UNLOCK, DELETE }
    public record AccountPage(List<ManagedAccount> items, boolean hasNext) {}

    private final AdminAccountRepository accounts;
    private final SessionRepository sessions;

    public AdminAccountService(AdminAccountRepository accounts, SessionRepository sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    public AdminAccountRepository.AccountTotals totals() {
        return accounts.totals();
    }

    public AccountPage list(String type, String status, String query, int page) {
        var rows = accounts.list(type, status, query.strip(), page * PAGE_SIZE, PAGE_SIZE + 1);
        return new AccountPage(rows.subList(0, Math.min(rows.size(), PAGE_SIZE)), rows.size() > PAGE_SIZE);
    }

    public ManagedAccount find(String id) {
        return accounts.find(id).orElseThrow(() ->
                new IamException(404, "IAM_ACCOUNT_NOT_FOUND", "Không tìm thấy tài khoản.", false));
    }

    @Transactional
    public void decide(String actorId, String id, long version, Action action, String reason) {
        if (actorId.equals(id)) {
            throw IamException.forbidden("IAM_SELF_MODERATION", "Bạn không thể xử lý tài khoản đang sử dụng.");
        }
        var account = find(id);
        String status = switch (action) {
            case LOCK -> "LOCKED";
            case UNLOCK -> "ACTIVE";
            case DELETE -> "INACTIVE";
        };
        boolean allowed = switch (action) {
            case LOCK -> account.status().equals("ACTIVE");
            case UNLOCK -> account.status().equals("LOCKED");
            case DELETE -> true;
        };
        if (!allowed || account.version() != version
                || !accounts.changeStatus(id, version, status, action == Action.DELETE)) {
            throw IamException.conflict("IAM_ACCOUNT_STATE_CHANGED", "Trạng thái tài khoản đã thay đổi. Hãy tải lại trang.");
        }
        if (action != Action.UNLOCK) {
            sessions.revokeAll(id);
        }
        accounts.recordDecision(id, actorId, action.name(), reason.strip());
    }
}
