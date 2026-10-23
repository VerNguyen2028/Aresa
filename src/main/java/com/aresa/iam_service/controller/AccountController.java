package com.aresa.iam_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/auth")
public class AccountController {
    @PostMapping("/register")
    public void registerAccount() {
    }

    @PostMapping("/oauth-registration")
    public void oauthRegistration() {}

    @PostMapping("/authorization")
    public void authorization() {}

    @PostMapping("/refresh")
    public void refresh() {}

    @PostMapping("/password-reset")
    public void passwordReset() {}

    @PostMapping("/login")
    public void login() {}

    @PostMapping("/logout")
    public void logout() {}

    @PostMapping("/password-reset/confirm")
    public void passwordResetConfirm() {}

    @PostMapping("/email-challenges")
    public void emailChallenges() {}

    @PostMapping("/email-challenges/confirm")
    public void emailChallengesConfirm() {}

}
