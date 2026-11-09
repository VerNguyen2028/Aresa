package com.aresa.iam_service.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

@RestController
@RequestMapping("/me")
public class AccountInformationChange {
    @GetMapping("/sessions")
    public void getSessions() {

    }

    @GetMapping("/identity-operations/{operationId}")
    public void getIdentityOperation() {}

    @GetMapping("/account-closure/{operationId}")
    public void getAccountClosureOperation() {

    }

    @DeleteMapping("/session/{sessionId}")
    public void deleteSession() {}

    @PostMapping("/email-change")
    public void emailChange() {}

    @PostMapping("/email-change/confirm")
    public void emailChangeConfirm() {

    }

    @PostMapping("/password-change")
    public void passwordChange() {}

    @PostMapping("/onboarding")
    public void onboarding() {

    }

    @PostMapping("/polity-acceptances")
    public void policyAcceptances() {}

    @PostMapping("/reauth")
    public void reauth() {

    }

    @PostMapping("/reauth/complete")
    public void reauthComplete() {}

    @PostMapping("/account-closure")
    public void accountClosure() {}
}

@RestController
@RequestMapping("/policies")
class Policy {
    @GetMapping("/current")
    public void getPolicyCurrent() {}

}
