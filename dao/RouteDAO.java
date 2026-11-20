package ggbackend.dao;

import ggbackend.model.Route;
import java.util.List;

public interface RouteDAO {
    void addRoute(Route route);
    List<Route> getAllRoutes();
}