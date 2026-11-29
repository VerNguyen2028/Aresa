package com.aresa.application.service;

import com.aresa.domain.exception.ServiceUnavailableException;
/** Fail closed until CT-FE/CT-GOV and MED file-usage adapters are approved. */
public class PublishingGuard {
    private final boolean demoBypassExternalChecks;

    public PublishingGuard(boolean demoBypassExternalChecks) {
        this.demoBypassExternalChecks = demoBypassExternalChecks;
    }

    public void beforePublish() {
        if (!demoBypassExternalChecks) {
            throw new ServiceUnavailableException(
                "Chưa binding CT-GOV/MED và IAM: chỉ được lưu nháp; demo có cờ opt-in riêng");
        }
    }
}
