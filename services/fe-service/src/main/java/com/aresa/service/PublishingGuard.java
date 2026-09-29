package com.aresa.service;

import com.aresa.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Fail closed until CT-FE/CT-GOV and MED file-usage adapters are approved. */
@Service
public class PublishingGuard {
    private final boolean demoBypassExternalChecks;

    public PublishingGuard(@Value("${app.publish.demo-bypass-external-checks:false}")
                           boolean demoBypassExternalChecks) {
        this.demoBypassExternalChecks = demoBypassExternalChecks;
    }

    public void beforePublish() {
        if (!demoBypassExternalChecks) {
            throw new ServiceUnavailableException(
                "Chưa binding CT-GOV/MED và IAM: chỉ được lưu nháp; demo có cờ opt-in riêng");
        }
    }
}
