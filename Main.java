package ggbackend;

import ggbackend.dao.RouteDAO;
import ggbackend.dao.impl.RouteDAOImpl;
import ggbackend.model.Route;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        RouteDAO routeDAO = new RouteDAOImpl();

        List<Route> routes = routeDAO.getAllRoutes();
        System.out.println("Total Routes Found: " + routes.size());
        System.out.println("------------------------------------------------------------------");
        for (Route r : routes) {
            System.out.printf("%-8s | %-22s | %-12s | %-8s | %.1f★%n",
                r.getRouteId(),
                r.getTitle(),
                r.getDifficulty(),
                r.getTerrain(),
                r.getRating()
            );
        }
    }
}