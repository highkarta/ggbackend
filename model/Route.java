package ggbackend.model;

public class Route {
    private String routeId;
    private String title;
    private String imageUrl;
    private int ridersCount;
    private String difficulty;
    private String terrain;
    private double distanceKm;
    private double elevationGainM;
    private String estTime;
    private double rating;
    private String bestSeason;

    public Route(String routeId, String title, String imageUrl, int ridersCount,
                 String difficulty, String terrain, double distanceKm,
                 double elevationGainM, String estTime, double rating, String bestSeason) {
        this.routeId = routeId;
        this.title = title;
        this.imageUrl = imageUrl;
        this.ridersCount = ridersCount;
        this.difficulty = difficulty;
        this.terrain = terrain;
        this.distanceKm = distanceKm;
        this.elevationGainM = elevationGainM;
        this.estTime = estTime;
        this.rating = rating;
        this.bestSeason = bestSeason;
    }

    public String getRouteId() { return routeId; }
    public String getTitle() { return title; }
    public String getImageUrl() { return imageUrl; }
    public int getRidersCount() { return ridersCount; }
    public String getDifficulty() { return difficulty; }
    public String getTerrain() { return terrain; }
    public double getDistanceKm() { return distanceKm; }
    public double getElevationGainM() { return elevationGainM; }
    public String getEstTime() { return estTime; }
    public double getRating() { return rating; }
    public String getBestSeason() { return bestSeason; }
}