package com.example.reportly.models;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FormTemplate implements Serializable {

    private String formTitle;
    private List<Section> sections;
    private long createdAt;
    private String formId;

    // --- Organization Info ---
    private String organizationName;
    private String organizationId; // <--- NEW FIELD (The UID)

    // Required empty constructor for Firebase
    public FormTemplate() {
    }

    // 2. PRIMARY CONSTRUCTOR
    public FormTemplate(String formTitle, List<Section> sections, String organizationName, String organizationId) {
        this.formTitle = formTitle;
        this.sections = sections;
        this.createdAt = System.currentTimeMillis();
        this.organizationName = organizationName;
        this.organizationId = organizationId;
    }

    // --- Getters ---
    public String getFormTitle() {
        return formTitle;
    }

    public List<Section> getSections() {
        return sections;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public String getFormId() {
        return formId;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    // --- Setters ---
    public void setFormId(String formId) {
        this.formId = formId;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public void setOrganizationId(String organizationId) {
        this.organizationId = organizationId;
    }

    // --- Helper for Card View ---
    public String getFormattedDate() {
        if (createdAt == 0)
            return "Date N/A";
        Date date = new Date(createdAt);
        SimpleDateFormat sdf = new SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault());
        return sdf.format(date);
    }

    // --- Inner Classes ---
    public static class Section implements Serializable {
        private String title;
        private List<Question> questions = new ArrayList<>();

        public Section() {
        }

        public Section(String title, List<Question> questions) {
            this.title = title;
            this.questions = questions;
        }

        public String getTitle() {
            return title;
        }

        public List<Question> getQuestions() {
            return questions;
        }
    }

    public static class Question implements Serializable {
        private String type;
        private String title;
        private List<String> options;
        private boolean sensitive = false; // NEW: Flag for encryption

        public Question() {
        }

        public Question(String type, String title, List<String> options) {
            this.type = type;
            this.title = title;
            this.options = options;
        }

        public String getType() {
            return type;
        }

        public String getTitle() {
            return title;
        }

        public List<String> getOptions() {
            return options;
        }

        public boolean isSensitive() {
            return sensitive;
        }

        public void setSensitive(boolean sensitive) {
            this.sensitive = sensitive;
        }
    }
}