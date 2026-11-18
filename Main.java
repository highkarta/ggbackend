package ggbackend;

import ggbackend.dao.RouteDAO;
import ggbackend.dao.impl.RouteDAOImpl;
import ggbackend.model.Route;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        RouteDAO routeDAO = new RouteDAOImpl();

        // 1. Insert a test route into MySQL
        Route testRoute = new Route(
            0,
            "Kasauli Hills Loop",
            65.5,
            1200.0,
            "2.5 hrs",
            "Mountains",
            4.8,
            "Winter"
        );
        routeDAO.addRoute(testRoute);

        // 2. Fetch and display all routes from MySQL
        List<Route> routes = routeDAO.getAllRoutes();
        for (Route r : routes) {
            System.out.println(r.getRouteId() + " | " + r.getTitle() + " | Rating: " + r.getRating());
        }
    }
}