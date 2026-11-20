package ggbackend.model;

import java.util.ArrayList;
import java.util.List;
public class CommunityPost {

    private int postId;
    private String content;
    private String mediaUrl;
    private int likes;
    private int shareCount;

public class CommunityPost {
    private int postId;
    private String content;
    private String mediaUrl;
    private int likes;
    private int shareCount;
    private List<Comment> comments;

    public CommunityPost(int postId, String content, String mediaUrl) {
    public CommunityPost(
        int postId,
        String content,
        String mediaUrl,
        int likes,
        int shareCount
    ) {
        this.postId = postId;
        this.content = content;
        this.mediaUrl = mediaUrl;
        this.likes = 0;
        this.shareCount = 0;
        this.comments = new ArrayList<>();
    }

    public void addHeart() {
        this.likes++;
    }

    public void shareToSocials() {
        this.shareCount++;
        System.out.println("Post #" + postId + " shared! Total shares: " + shareCount);
    }

    public void addComment(Comment comment) {
        if (comment != null) {
            this.comments.add(comment);
        }
    }

    public int getPostId() { return postId; }
    public String getContent() { return content; }
    public String getMediaUrl() { return mediaUrl; }
    public int getLikes() { return likes; }
    public int getShareCount() { return shareCount; }
    public List<Comment> getComments() { return comments; }
}
    public void shareToSocials() {}

    public void addComment(Comment comment) {}

    public void addHeart() {}

    // Getters and Setters
    public int getPostId() {
        return postId;
    }

    public void setPostId(int postId) {
        this.postId = postId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }

    public int getLikes() {
        return likes;
    }

    public void setLikes(int likes) {
        this.likes = likes;
    }

    public int getShareCount() {
        return shareCount;
    }

    public void setShareCount(int shareCount) {
        this.shareCount = shareCount;
    }
}
