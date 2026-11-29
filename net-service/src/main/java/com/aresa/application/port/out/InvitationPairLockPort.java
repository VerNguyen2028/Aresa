package com.aresa.application.port.out;

public interface InvitationPairLockPort {
    void lock(String firstUserId, String secondUserId);
    void lockCompanyFollow(String followerId, String companyId);
    long bumpVersion(String firstUserId, String secondUserId);
    long currentVersion(String firstUserId, String secondUserId);
}