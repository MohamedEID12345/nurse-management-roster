// Note.java
package com.eid.nursemanagement;

import com.google.firebase.Timestamp;

public class Note {
    private String id;
    private String title;
    private String details;
    private Timestamp timestamp;

    public Note() {
        // مطلوب لـ Firestore
    }

    public Note(String title, String details) {
        this.title = title;
        this.details = details;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public String getDetails() { return details; }
    public Timestamp getTimestamp() { return timestamp; }
}