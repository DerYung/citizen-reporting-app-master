package com.example.reportly.models;

import com.google.firebase.firestore.PropertyName;

public class NotificationItem {
    private String title;
    private String message;
    private long timestamp;
    private boolean isRead;
    private String reportId;
    private String notificationId;

    // 1. Empty Constructor (Required for Firebase)
    public NotificationItem() { }

    // 2. Full Constructor
    public NotificationItem(String title, String message, long timestamp, boolean isRead, String reportId) {
        this.title = title;
        this.message = message;
        this.timestamp = timestamp;
        this.isRead = isRead;
        this.reportId = reportId;
    }

    // 3. Getters and Setters
    public String getTitle() { return title; }
    public String getMessage() { return message; }

    // CHANGED RETURN TYPE TO long
    public long getTimestamp() { return timestamp; }

    @PropertyName("isRead")
    public boolean isRead() { return isRead; }
    
    @PropertyName("isRead")
    public void setRead(boolean read) {
        this.isRead = read;
    }
    
    public String getReportId() { return reportId; }
    public String getNotificationId() { return notificationId; }
    public void setNotificationId(String notificationId) { this.notificationId = notificationId; }
}