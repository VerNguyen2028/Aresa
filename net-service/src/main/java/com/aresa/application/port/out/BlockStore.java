package com.aresa.application.port.out;

public interface BlockStore {
    boolean existsByBlockerIdAndBlockedUserId(String blockerId, String blockedUserId);
}