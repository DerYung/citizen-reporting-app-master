package com.example.reportly.models;

public class StatusUpdate {
    private String message;
    private long timestamp;

    public StatusUpdate() {} // Required for Firebase
    public StatusUpdate(String message, long timestamp) {
        this.message = message;
        this.timestamp = timestamp;
    }
    public String getMessage() { return message; }
    public long getTimestamp() { return timestamp; }
}