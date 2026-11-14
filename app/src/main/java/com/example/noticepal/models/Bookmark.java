package com.example.noticepal.models;

public class Bookmark {
    private String bookmarkId;
    private String userId;
    private String noticeId;
    private long savedDate;

    public Bookmark() {
        // Required for Firestore
    }

    public Bookmark(String bookmarkId, String userId, String noticeId, long savedDate) {
        this.bookmarkId = bookmarkId;
        this.userId = userId;
        this.noticeId = noticeId;
        this.savedDate = savedDate;
    }

    public String getBookmarkId() { return bookmarkId; }
    public void setBookmarkId(String bookmarkId) { this.bookmarkId = bookmarkId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getNoticeId() { return noticeId; }
    public void setNoticeId(String noticeId) { this.noticeId = noticeId; }

    public long getSavedDate() { return savedDate; }
    public void setSavedDate(long savedDate) { this.savedDate = savedDate; }
}
