package ggbackend.model;

import java.util.ArrayList;
import java.util.List;

public class Route {

    private int routeId;
    private String title;
    private double distance;
    private double elevationGain;
    private String estTime;
    private String terrain;
    private double rating;
    private String bestSeason;

    public Route() {}

    public Route(
        int routeId,
        String title,
        double distance,
        double elevationGain,
        String estTime,
        String terrain,
        double rating,
        String bestSeason
    ) {
        this.routeId = routeId;
        this.title = title;
        this.distance = distance;
        this.elevationGain = elevationGain;
        this.estTime = estTime;
        this.terrain = terrain;
        this.rating = rating;
        this.bestSeason = bestSeason;
    }

    public String getDetails() {
        return "Route Details";
    }

    public List<Checklist> getChecklist() {
        return new ArrayList<>();
    }

    // Getters and Setters
    public int getRouteId() {
        return routeId;
    }

    public void setRouteId(int routeId) {
        this.routeId = routeId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getDistance() {
        return distance;
    }

    public void setDistance(double distance) {
        this.distance = distance;
    }

    public double getElevationGain() {
        return elevationGain;
    }

    public void setElevationGain(double elevationGain) {
        this.elevationGain = elevationGain;
    }

    public String getEstTime() {
        return estTime;
    }

    public void setEstTime(String estTime) {
        this.estTime = estTime;
    }

    public String getTerrain() {
        return terrain;
    }

    public void setTerrain(String terrain) {
        this.terrain = terrain;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public String getBestSeason() {
        return bestSeason;
    }

    public void setBestSeason(String bestSeason) {
        this.bestSeason = bestSeason;
    }
}
