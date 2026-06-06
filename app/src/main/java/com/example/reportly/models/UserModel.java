package com.example.reportly.models;

import com.google.firebase.firestore.PropertyName;

public class UserModel {
    private String uid;
    private String displayName; // Matches your DB field "displayName"
    private String email;
    private String role;        // Matches your DB field "role"
    private boolean isBlocked;  // If missing in DB, it defaults to false (Good)

    // 1. Empty Constructor (REQUIRED for Firestore)
    public UserModel() {
    }

    // 2. Full Constructor
    public UserModel(String uid, String displayName, String email, String role, boolean isBlocked) {
        this.uid = uid;
        this.displayName = displayName;
        this.email = email;
        this.role = role;
        this.isBlocked = isBlocked;
    }

    // 3. Getters and Setters
    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
    @PropertyName("isBlocked")
    public boolean isBlocked() {
        return isBlocked;
    }
    @PropertyName("isBlocked")
    public void setBlocked(boolean blocked) {
        isBlocked = blocked;
    }
}