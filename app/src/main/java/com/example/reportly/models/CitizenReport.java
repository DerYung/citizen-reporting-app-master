package com.example.reportly.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CitizenReport implements Serializable {
    private String reportId;
    private String formId;
    private String reportTitle;
    private String userId;
    private String status;
    private String organizationId;
    private long timestamp;
    private Map<String, Object> answers;
    private List<ReportUpdate> updateHistory;

    // Default constructor required for Firestore
    public CitizenReport() {
        this.updateHistory = new ArrayList<>();
    }

    public CitizenReport(String formId, String reportTitle, String userId, Map<String, Object> answers, String organizationId) {
        this.formId = formId;
        this.reportTitle = reportTitle;
        this.userId = userId;
        this.answers = answers;
        this.status = "Pending";
        this.timestamp = System.currentTimeMillis();
        this.updateHistory = new ArrayList<>();
        this.organizationId = organizationId;
    }

    // --- GETTERS AND SETTERS ---

    public String getReportId() { return reportId; }
    public void setReportId(String reportId) { this.reportId = reportId; }

    public String getFormId() { return formId; }
    public void setFormId(String formId) { this.formId = formId; }

    public String getReportTitle() { return reportTitle; }
    public void setReportTitle(String reportTitle) { this.reportTitle = reportTitle; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOrganizationId() { return organizationId; }
    public void setOrganizationId(String organizationId) { this.organizationId = organizationId; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public Map<String, Object> getAnswers() { return answers; }
    public void setAnswers(Map<String, Object> answers) { this.answers = answers; }

    public List<ReportUpdate> getUpdateHistory() {
        if (updateHistory == null) updateHistory = new ArrayList<>();
        return updateHistory;
    }
    public void setUpdateHistory(List<ReportUpdate> updateHistory) {
        this.updateHistory = updateHistory;
    }
}