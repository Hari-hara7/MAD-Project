package com.example.noticepal.models;

import java.io.Serializable;

public class Notice implements Serializable {
    private String noticeId;
    private String title;
    private String description;
    private String category;
    private String department;
    private String priority;
    private String postedBy;
    private String postedById;
    private long postedDate;
    private String expiryDate;
    private String status;

    public Notice() {
        // Required for Firestore
    }

    public Notice(String noticeId, String title, String description, String category,
                  String department, String priority, String postedBy, String postedById,
                  long postedDate, String expiryDate, String status) {
        this.noticeId = noticeId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.department = department;
        this.priority = priority;
        this.postedBy = postedBy;
        this.postedById = postedById;
        this.postedDate = postedDate;
        this.expiryDate = expiryDate;
        this.status = status;
    }

    public String getNoticeId() { return noticeId; }
    public void setNoticeId(String noticeId) { this.noticeId = noticeId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getPostedBy() { return postedBy; }
    public void setPostedBy(String postedBy) { this.postedBy = postedBy; }

    public String getPostedById() { return postedById; }
    public void setPostedById(String postedById) { this.postedById = postedById; }

    public long getPostedDate() { return postedDate; }
    public void setPostedDate(long postedDate) { this.postedDate = postedDate; }

    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
