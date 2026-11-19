package ggbackend.model;

public class Blog {

    private int blogId;
    private String title;
    private String markdownContent;
    private int views;

    public Blog() {}

    public Blog(int blogId, String title, String markdownContent, int views) {
        this.blogId = blogId;
        this.title = title;
        this.markdownContent = markdownContent;
        this.views = views;
    }

    // Getters and Setters
    public int getBlogId() {
        return blogId;
    }

    public void setBlogId(int blogId) {
        this.blogId = blogId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMarkdownContent() {
        return markdownContent;
    }

    public void setMarkdownContent(String markdownContent) {
        this.markdownContent = markdownContent;
    }

    public int getViews() {
        return views;
    }

    public void setViews(int views) {
        this.views = views;
    }
}
