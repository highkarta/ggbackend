package ggbackend.model;

import java.util.Date;

public class Comment {

    private int commentId;
    private String text;
    private Date timestamp;

    public Comment() {}

    public Comment(int commentId, String text, Date timestamp) {
        this.commentId = commentId;
        this.text = text;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public int getCommentId() {
        return commentId;
    }

    public void setCommentId(int commentId) {
        this.commentId = commentId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }
}
