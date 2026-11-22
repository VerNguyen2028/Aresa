package com.aresa.rec.adapter.in.scheduling;

import com.aresa.rec.application.port.in.RecruitmentUseCases;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class JobExpiryScheduler {
    private final RecruitmentUseCases recruitment;

    public JobExpiryScheduler(RecruitmentUseCases recruitment) {
        this.recruitment = recruitment;
    }

    @Scheduled(fixedDelayString = "${app.jobs.expiry-check-ms:30000}")
    public void closeExpiredJobs() {
        recruitment.closeExpiredJobs();
    }
}
