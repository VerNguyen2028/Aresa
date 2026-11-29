package com.aresa.domain;

import java.time.LocalDateTime;

public class ConnectionInvitation {
    private String id;
    private String senderId;
    private String receiverId;
    private String pairLowId;
    private String pairHighId;
    private String message;
    private InvitationStatus status;
    private Long version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    public String getPairLowId() { return pairLowId; }
    public void setPairLowId(String pairLowId) { this.pairLowId = pairLowId; }
    public String getPairHighId() { return pairHighId; }
    public void setPairHighId(String pairHighId) { this.pairHighId = pairHighId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public InvitationStatus getStatus() { return status; }
    public void setStatus(InvitationStatus status) { this.status = status; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
