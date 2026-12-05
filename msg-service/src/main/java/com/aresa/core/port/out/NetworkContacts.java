package com.aresa.core.port.out;

import java.util.UUID;

public interface NetworkContacts {
    Names resolveDirectoryContact(UUID senderId, UUID targetId, String token);
    void requireNotBlocked(UUID senderId, UUID targetId);

    record Names(String sender, String target) {}
}
