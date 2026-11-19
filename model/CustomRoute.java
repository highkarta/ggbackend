package ggbackend.model;

import java.util.List;

public class CustomRoute {

    private int customRouteId;
    private String startLocation;
    private String endLocation;
    private List<String> pointsOfInterest;
    private String elevationProfileUrl;

    public CustomRoute() {}

    public CustomRoute(
        int customRouteId,
        String startLocation,
        String endLocation,
        List<String> pointsOfInterest,
        String elevationProfileUrl
    ) {
        this.customRouteId = customRouteId;
        this.startLocation = startLocation;
        this.endLocation = endLocation;
        this.pointsOfInterest = pointsOfInterest;
        this.elevationProfileUrl = elevationProfileUrl;
    }

    public void saveCustomRoute() {}

    public void exportGPX() {}

    // Getters and Setters
    public int getCustomRouteId() {
        return customRouteId;
    }

    public void setCustomRouteId(int customRouteId) {
        this.customRouteId = customRouteId;
    }

    public String getStartLocation() {
        return startLocation;
    }

    public void setStartLocation(String startLocation) {
        this.startLocation = startLocation;
    }

    public String getEndLocation() {
        return endLocation;
    }

    public void setEndLocation(String endLocation) {
        this.endLocation = endLocation;
    }

    public List<String> getPointsOfInterest() {
        return pointsOfInterest;
    }

    public void setPointsOfInterest(List<String> pointsOfInterest) {
        this.pointsOfInterest = pointsOfInterest;
    }

    public String getElevationProfileUrl() {
        return elevationProfileUrl;
    }

    public void setElevationProfileUrl(String elevationProfileUrl) {
        this.elevationProfileUrl = elevationProfileUrl;
    }
}
