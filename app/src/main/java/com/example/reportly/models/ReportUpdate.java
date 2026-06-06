package com.example.reportly.models;

import java.io.Serializable;

public class ReportUpdate implements Serializable {
    private String status;
    private String comment;
    private long timestamp;

    public ReportUpdate() {} // Required for Firebase

    public ReportUpdate(String status, String comment) {
        this.status = status;
        this.comment = comment;
        this.timestamp = System.currentTimeMillis();
    }

    public String getStatus() { return status; }
    public String getComment() { return comment; }
    public long getTimestamp() { return timestamp; }
}