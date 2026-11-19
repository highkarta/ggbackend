package ggbackend.model;

import java.util.ArrayList;
import java.util.List;

public class CommunityPost {
    private int postId;
    private String content;
    private String mediaUrl;
    private int likes;
    private int shareCount;
    private List<Comment> comments;

    public CommunityPost(int postId, String content, String mediaUrl) {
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