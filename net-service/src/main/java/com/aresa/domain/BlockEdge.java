package com.aresa.domain;

import java.time.LocalDateTime;

public class BlockEdge {
    private String id;
    private String blockerId;
    private String blockedUserId;
    private LocalDateTime createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getBlockerId() { return blockerId; }
    public void setBlockerId(String blockerId) { this.blockerId = blockerId; }
    public String getBlockedUserId() { return blockedUserId; }
    public void setBlockedUserId(String blockedUserId) { this.blockedUserId = blockedUserId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
