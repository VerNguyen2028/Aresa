package com.aresa.iam_service.service;

import com.aresa.iam_service.entity.Account;
import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.repository.AccountRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordChangeServiceTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final AuthService auth = mock(AuthService.class);
    private final JdbcTemplate db = mock(JdbcTemplate.class);
    private final JavaMailSender mail = mock(JavaMailSender.class);
    private final PasswordChangeService changes;

    @SuppressWarnings("unchecked")
    PasswordChangeServiceTest() {
        ObjectProvider<JavaMailSender> sender = mock(ObjectProvider.class);
        when(sender.getIfAvailable()).thenReturn(mail);
        when(accounts.findById("user")).thenReturn(Optional.of(new Account("user", "issuer", "subject",
                "me@example.test", true, "ACTIVE", 1, 3, true, null, "QA", true)));
        changes = new PasswordChangeService(accounts, auth, db, sender, "sender@example.test");
    }

    @Test
    void refusesUnrelatedEmailBeforeIssuingCode() {
        assertThatThrownBy(() -> changes.send("user", "session", "other@example.test"))
                .isInstanceOf(IamException.class);
        verifyNoInteractions(mail, db, auth);
    }

    @Test
    void sendsOnlyToAccountAddressAndKeepsOnlyAHash() {
        var hash = ArgumentCaptor.forClass(String.class);
        when(db.update(anyString(), eq("user"), eq("session"), eq(3L), hash.capture())).thenReturn(1);
        changes.send("user", "session", "ME@example.test");
        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly("me@example.test");
        var matcher = java.util.regex.Pattern.compile("\\b[0-9]{6}\\b").matcher(message.getValue().getText());
        assertThat(matcher.find()).isTrue();
        assertThat(new BCryptPasswordEncoder().matches(matcher.group(), hash.getValue())).isTrue();
    }

    @Test
    void onlyValidCodeForSameSessionAndEmailVersionStartsPasswordAction() {
        when(db.queryForList(anyString(), eq(String.class), eq("user"), eq("session"), eq(3L)))
                .thenReturn(List.of(new BCryptPasswordEncoder().encode("001234")));
        assertThatThrownBy(() -> changes.verify("user", "other", "001234")).isInstanceOf(IamException.class);
        assertThatThrownBy(() -> changes.verify("user", "session", "000000")).isInstanceOf(IamException.class);
        verifyNoInteractions(auth);
        changes.verify("user", "session", "001234");
        verify(auth).startPasswordChange("user");
        verify(db).update(contains("code_hash = NULL"), eq("user"));
    }
}
