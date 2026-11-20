package ggbackend.model;

import java.util.ArrayList;
import java.util.List;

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
    private List<Checklist> checklist;

    public Route() {
        this.checklist = new ArrayList<>();
    }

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
        this.checklist = new ArrayList<>();
    }

    public String getDetails() {
        return title + " (" + difficulty + ", " + terrain + ") | " + distanceKm + " km | +" + elevationGainM + " m | " + rating + "★";
    }

    public List<Checklist> getChecklist() {
        return checklist;
    }

    public void setChecklist(List<Checklist> checklist) {
        this.checklist = checklist;
    }

    public String getRouteId() { return routeId; }
    public void setRouteId(String routeId) { this.routeId = routeId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public int getRidersCount() { return ridersCount; }
    public void setRidersCount(int ridersCount) { this.ridersCount = ridersCount; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getTerrain() { return terrain; }
    public void setTerrain(String terrain) { this.terrain = terrain; }

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }

    public double getElevationGainM() { return elevationGainM; }
    public void setElevationGainM(double elevationGainM) { this.elevationGainM = elevationGainM; }

    public String getEstTime() { return estTime; }
    public void setEstTime(String estTime) { this.estTime = estTime; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public String getBestSeason() { return bestSeason; }
    public void setBestSeason(String bestSeason) { this.bestSeason = bestSeason; }
}