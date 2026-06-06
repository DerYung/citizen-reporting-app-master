package com.example.reportly.models;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class AuditLog {
    private String adminId;
    private String adminEmail;
    private String actionType; // e.g., "BLOCK_USER", "DELETE_REPORT"
    private String targetUserId; // The ID of the person being blocked
    private String details;
    @ServerTimestamp
    private Date timestamp;

    // Empty constructor for Firebase
    public AuditLog() {}

    public AuditLog(String adminId, String adminEmail, String actionType, String targetUserId, String details) {
        this.adminId = adminId;
        this.adminEmail = adminEmail;
        this.actionType = actionType;
        this.targetUserId = targetUserId;
        this.details = details;
    }

    // Getters
    public String getAdminId() { return adminId; }
    public String getAdminEmail() { return adminEmail; }
    public String getActionType() { return actionType; }
    public String getTargetUserId() { return targetUserId; }
    public String getDetails() { return details; }
    public Date getTimestamp() { return timestamp; }
}