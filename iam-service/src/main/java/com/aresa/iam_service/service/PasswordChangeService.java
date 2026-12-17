package com.aresa.iam_service.service;

import com.aresa.iam_service.entity.Account;
import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.repository.AccountRepository;
import java.security.SecureRandom;
import java.util.Locale;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordChangeService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final BCryptPasswordEncoder codes = new BCryptPasswordEncoder();
    private final AccountRepository accounts;
    private final AuthService auth;
    private final JdbcTemplate db;
    private final ObjectProvider<JavaMailSender> mail;
    private final String from;

    public PasswordChangeService(AccountRepository accounts, AuthService auth,
                                 JdbcTemplate db, ObjectProvider<JavaMailSender> mail,
                                 @Value("${IAM_MAIL_FROM:}") String from) {
        this.accounts = accounts;
        this.auth = auth;
        this.db = db;
        this.mail = mail;
        this.from = from;
    }

    private Account owner(String id) {
        return accounts.findById(id).filter(a -> "ACTIVE".equals(a.status()) && a.email() != null)
                .orElseThrow(() -> IamException.forbidden("IAM_PASSWORD_ACCOUNT", "Vui lòng đăng nhập lại."));
    }

    @Transactional
    public void send(String accountId, String sid, String email) {
        Account account = owner(accountId);
        if (!account.email().equalsIgnoreCase(email.trim()))
            throw IamException.badRequest("IAM_PASSWORD_EMAIL", "Email không khớp với tài khoản đang đăng nhập.");
        JavaMailSender sender = mail.getIfAvailable();
        if (sender == null || from.isBlank())
            throw IamException.unavailable("IAM_PASSWORD_MAIL", "Chưa cấu hình dịch vụ gửi mã OTP.");
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        int issued = db.update("""
                INSERT INTO iam.password_change (account_id, session_id, email_version, code_hash)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (account_id) DO UPDATE SET session_id = excluded.session_id,
                    email_version = excluded.email_version, code_hash = excluded.code_hash,
                    attempts = 0, sent_at = now(), expires_at = excluded.expires_at
                WHERE password_change.sent_at <= now() - interval '60 seconds'
                """, accountId, sid, account.emailVersion(), codes.encode(code));
        if (issued == 0)
            throw new IamException(429, "IAM_PASSWORD_WAIT", "Vui lòng đợi 60 giây giữa hai lần gửi mã.", true);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(account.email());
        message.setSubject("Aresa – Mã xác nhận đổi mật khẩu");
        message.setText("Mã OTP đổi mật khẩu Aresa của bạn là " + code
                + ". Mã có hiệu lực trong 5 phút và chỉ dùng một lần.\n"
                + "Không chia sẻ mã này với bất kỳ ai. Nếu bạn không yêu cầu đổi mật khẩu, hãy bỏ qua thư này.");
        try {
            sender.send(message);
        } catch (MailException failure) {
            throw IamException.unavailable("IAM_PASSWORD_MAIL", "Không gửi được mã OTP. Vui lòng thử lại.");
        }
    }

    // Failed attempts must commit even when the submitted code is rejected.
    @Transactional(noRollbackFor = IamException.class)
    public AuthService.LoginStart verify(String accountId, String sid, String code) {
        String hash = db.queryForList("""
                UPDATE iam.password_change SET attempts = attempts + 1
                WHERE account_id = ? AND session_id = ? AND email_version = ?
                    AND code_hash IS NOT NULL AND expires_at > now() AND attempts < 5
                RETURNING code_hash
                """, String.class, accountId, sid, owner(accountId).emailVersion()).stream().findFirst()
                .orElseThrow(() -> IamException.badRequest("IAM_PASSWORD_EXPIRED",
                        "Mã OTP đã hết hạn hoặc không còn hiệu lực. Vui lòng gửi lại mã."));
        if (!codes.matches(code, hash))
            throw IamException.badRequest("IAM_PASSWORD_CODE", "Mã OTP không đúng. Vui lòng kiểm tra lại.");
        var start = auth.startPasswordChange(accountId);
        db.update("UPDATE iam.password_change SET code_hash = NULL WHERE account_id = ?", accountId);
        return start;
    }
}
