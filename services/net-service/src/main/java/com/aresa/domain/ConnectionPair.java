package com.aresa.domain;

import java.time.Instant;

public class ConnectionPair {
    private String id;
    private String lowUserId;
    private String highUserId;
    private long version;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getLowUserId() { return lowUserId; }
    public void setLowUserId(String lowUserId) { this.lowUserId = lowUserId; }
    public String getHighUserId() { return highUserId; }
    public void setHighUserId(String highUserId) { this.highUserId = highUserId; }
    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
