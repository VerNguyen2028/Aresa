package com.aresa.domain;

import java.time.LocalDateTime;

public class Connection {
    private String id;
    private String userLowId;
    private String userHighId;
    private Long version;
    private LocalDateTime createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserLowId() { return userLowId; }
    public void setUserLowId(String userLowId) { this.userLowId = userLowId; }
    public String getUserHighId() { return userHighId; }
    public void setUserHighId(String userHighId) { this.userHighId = userHighId; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
