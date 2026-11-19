package ggbackend.model;

public class CommunityPost {

    private int postId;
    private String content;
    private String mediaUrl;
    private int likes;
    private int shareCount;

    public CommunityPost() {}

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
        this.likes = likes;
        this.shareCount = shareCount;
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
