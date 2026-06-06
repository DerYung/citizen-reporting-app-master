package com.example.reportly.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class representing a Resource in the Resource Hub.
 * Used for both Citizen (read-only) and Admin (CRUD) operations.
 */
public class Resource implements Serializable {
    private String resourceId;
    private String title;
    private String description;
    private String thumbnailUrl;
    private String fileUrl;
    private String fileType; // .pdf, .word, .png, .jpg, .mov, .txt
    private String category; // Civic Rights, Safety, Ethics
    private List<String> externalLinks;
    private long timestamp;

    // Default constructor required for Firestore
    public Resource() {
        this.externalLinks = new ArrayList<>();
        this.timestamp = System.currentTimeMillis();
    }

    public Resource(String title, String description, String category) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.externalLinks = new ArrayList<>();
        this.timestamp = System.currentTimeMillis();
    }

    // --- GETTERS AND SETTERS ---

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public List<String> getExternalLinks() {
        if (externalLinks == null) {
            externalLinks = new ArrayList<>();
        }
        return externalLinks;
    }

    public void setExternalLinks(List<String> externalLinks) {
        this.externalLinks = externalLinks;
    }

    public void addExternalLink(String link) {
        if (externalLinks == null) {
            externalLinks = new ArrayList<>();
        }
        externalLinks.add(link);
    }

    public void removeExternalLink(String link) {
        if (externalLinks != null) {
            externalLinks.remove(link);
        }
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
