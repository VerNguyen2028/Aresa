package com.aresa.feed.application.port.out;

import java.util.UUID;

public interface FeedIdentity {
    String accountName(UUID actor, String token);
    String verifiedCompanyName(UUID company, String token);
}
