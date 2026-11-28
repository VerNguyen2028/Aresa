//package com.aresa.iam_service.service;
//
//import com.aresa.iam_service.entity.Actor;
//import com.aresa.iam_service.exception.IamException;
//import com.aresa.iam_service.entity.IamSession;
//import com.aresa.iam_service.entity.Account;
//import org.springframework.stereotype.Service;
//import org.springframework.security.oauth2.jwt.Jwt;
//
//import java.time.Instant;
//import java.util.Map;
//import java.util.Set;
//
//@Service
//public class AccessService {
//
//    private static final Set<String> REMEDIES = Set.of(
//            "EMAIL_VERIFY", "POLICY_ACCEPT", "ONBOARDING", "LOGOUT"
//    );
//    private final AccountRepository accounts;
//    private final SessionRepository sessions;
//    private final IamProperties props;
//
//    public AccessService(AccountRepository accounts,
//                         SessionRepository sessions,
//                         IamProperties props) {
//        this.accounts = accounts;
//        this.props = props;
//        this.sessions = sessions;
//    }
//
//    public Actor require(Jwt jwt, String action) {
//        if(jwt == null) {
//            throw IamException.unAuthenticated("IAM_UNAUTHENTICATED. ", "The request is missing authentication information.");
//        }
//
//        Account account = accounts.findByIdentity(jwt.getIssuer().toString(), jwt.getSubject()).orElseThrow(() -> IamException.forbidden("IAM_REGISTRATION_REQUIRED", "Complete registration first."));
//        String sid = jwt.getClaimAsString("sid");
//        IamSession session = sessions.findByProvider(account.id(), sid).orElseThrow(() -> new IamException(401, "IAM_SESSION_INVALID", "Session is not active.", false));
//        validate(account, session, action);
//        return new Actor(account, session);
//    }
//
//    private void validate(Account account, IamSession session, String action) {
//        if(!session.accountId().equals(account.id())
//                || session.revokedAt() != null
//                || !session.expiresAt().isAfter(Instant.now())
//                || session.securityVersion() != account.securityVersion()) {
//
//            throw new IamException(401, "IAM_SESSION_INVALD. " , "Session is not active.", false);
//        }
//
//        if(!Set.of("ACTIVE", "PENDING").contains(account.status())) {
//            throw IamException.forbidden("IAM_ACCESS_DENIED. ", "Account access is blocked.");
//        }
//
//        if(!active(account) && !REMEDIES.contains(action)) {
//            throw IamException.forbidden("IAM_GATE_DENIED. ", "Complete email verification.");
//        }
//
//
//    }
//    private boolean active(Account account) {
//        return account.emailVerified() && account.onboardingComplete()
//                && props.get("current-policy", "2026-10").equals(account.policyVersion());
//    }
//
//    public Map<String, Object> context(Account account, IamSession session) {
//        return Map.of("accountId", account.id(),
//                "sessionId", session.id(),
//                "accessState", active(account) ? "ACTIVE" : "RESTRICTED",
//                "securityVersion", Long.toString(account.securityVersion()),
//                "gates", Map.of("emailVerified", account.emailVerified()),
//                "termsAccepted", props.get("current-policy", "2026-10").equals(account.policyVersion()),
//                "onboardingComplete", account.onboardingComplete());
//    }
//
//    // 1 account -> nhiều session
//    // Khi một yêu cầu gửi tới sẽ trả qua các bước xử lý sau:
//    // B1: Kiểm tra xem yêu cầu có thông tin xác thực không.
//    // B2: Trong trường hợp có JWt thì kiểm tra xem tài khoản có tồn tài không.
//    // B3: Nếu tài khoản tồn tài, thì tìm kiếm các danh sách session gắn với tài khoản đó.
//    // B4: Kèm theo hành động, xác định yêu cầu có hợp lệ không.
//    // B5: Nếu hợp lệ thì ....
//}
