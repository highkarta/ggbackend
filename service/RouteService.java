package ggbackend.service;

import ggbackend.dao.RouteDAO;
import ggbackend.dao.impl.RouteDAOImpl;
import ggbackend.model.Route;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


public class RouteService {
    private final RouteDAO routeDAO = new RouteDAOImpl();

    // Filter routes with rating >= minRating, sorted highest first
    public List<Route> getTopRatedRoutes(double minRating) {
        return routeDAO.getAllRoutes().stream()
                .filter(r -> r.getRating() >= minRating)
                .sorted(Comparator.comparingDouble(Route::getRating).reversed())
                .collect(Collectors.toList());
    }

    // Group all routes by their difficulty level
    public Map<String, List<Route>> groupRoutesByDifficulty() {
        return routeDAO.getAllRoutes().stream()
                .collect(Collectors.groupingBy(r -> String.valueOf(r.getDifficulty())));
    }

    // Filter routes by terrain (e.g., "Mountain", "Coastal")
    public List<Route> filterByTerrain(String terrain) {
        return routeDAO.getAllRoutes().stream()
                .filter(r -> r.getTerrain() != null && r.getTerrain().equalsIgnoreCase(terrain))
                .collect(Collectors.toList());
    }
    public List<Route> getTopRatedRoutesParallel(double minRating) {
        return routeDAO.getAllRoutes()
                .parallelStream()
                .filter(r -> r.getRating() >= minRating)
                .sorted(Comparator.comparingDouble(Route::getRating).reversed())
                .collect(Collectors.toList());
    }

    public Map<String, List<Route>> groupRoutesByDifficultyParallel() {
        return routeDAO.getAllRoutes()
                .parallelStream()
                .collect(Collectors.groupingByConcurrent(Route::getDifficulty));
    }
}