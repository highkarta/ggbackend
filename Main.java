package ggbackend;

import ggbackend.dao.CustomBikeDAO;
import ggbackend.dao.RiderDAO;
import ggbackend.dao.RouteDAO;
import ggbackend.dao.impl.CustomBikeDAOImpl;
import ggbackend.dao.impl.RiderDAOImpl;
import ggbackend.dao.impl.RouteDAOImpl;
import ggbackend.exception.AuthenticationException;
import ggbackend.model.*;
import ggbackend.service.AuthService;
import ggbackend.service.MapIntegrationService;
import ggbackend.service.RouteService;
import ggbackend.util.GPXParser;
import ggbackend.util.PasswordUtil;

import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("       GEAR & GHATS - BACKEND EVALUATION DEMO             ");
        System.out.println("==========================================================\n");

        // -----------------------------------------------------------------
        // 1. MYSQL JDBC & JAVA STREAMS (Routes Module)
        // -----------------------------------------------------------------
        System.out.println(">>> [1] ROUTES MODULE (MySQL JDBC + Java Streams)");
        RouteDAO routeDAO = new RouteDAOImpl();
        RouteService routeService = new RouteService();

        List<Route> allRoutes = routeDAO.getAllRoutes();
        System.out.println("Loaded " + allRoutes.size() + " routes from MySQL.");

        System.out.println("\nTop Rated Routes (4.8★ and above):");
        routeService.getTopRatedRoutes(4.8).forEach(r ->
            System.out.printf("  - %-22s | %-10s | %.1f★ | %,d riders%n",
                r.getTitle(), r.getTerrain(), r.getRating(), r.getRidersCount())
        );

        System.out.println("\nRoutes Grouped by Difficulty:");
        Map<String, List<Route>> grouped = routeService.groupRoutesByDifficulty();
        grouped.forEach((diff, list) ->
            System.out.println("  - " + diff + ": " + list.size() + " routes")
        );

        // -----------------------------------------------------------------
        // 2. RIDER REGISTRATION & AUTHENTICATION (Transaction + ASCII +5)
        // -----------------------------------------------------------------
        System.out.println("\n>>> [2] RIDER REGISTRATION & AUTHENTICATION");
        RiderDAO riderDAO = new RiderDAOImpl();

        // Unique email so you can re-run the demo without duplicate key errors
        String demoEmail = "rider" + (System.currentTimeMillis() % 10000) + "@gearghats.com";
        String rawPassword = "ride123";
        String hashedPassword = PasswordUtil.hashPassword(rawPassword);

        System.out.println("Password Encryption (ASCII +5): " + rawPassword + " -> " + hashedPassword);
        Rider newRider = new Rider(0, "Karan Malhotra", demoEmail, hashedPassword, true, 1, 150, 0, "DL-04-2026-7721");
        riderDAO.addRider(newRider);

        AuthService authService = new AuthService();
        try {
            // Valid login using a seeded rider from MySQL
            authService.authenticate("aarav.sharma@gearghats.com", "ride123");
            authService.sendOTP("aarav.sharma@gearghats.com");

            // Invalid login to demonstrate custom AuthenticationException
            System.out.println("Testing wrong password...");
            authService.authenticate("aarav.sharma@gearghats.com", "wrongPass");
        } catch (AuthenticationException e) {
            System.out.println("Caught Custom Exception -> " + e.getMessage());
        }
        authService.logout();

        // -----------------------------------------------------------------
        // 3. CUSTOM BIKE GARAGE (CRUD with MySQL)
        // -----------------------------------------------------------------
        System.out.println("\n>>> [3] CUSTOM BIKE GARAGE (MySQL CRUD)");
        CustomBikeDAO bikeDAO = new CustomBikeDAOImpl();
        Bike himalayan = new Bike(0, "Royal Enfield", "Himalayan 450", 452, "Aux Lights, Knuckle Guards, Saddle Stays");
        bikeDAO.addBike(himalayan);
        System.out.println("Total Bikes in Database: " + bikeDAO.getAllBikes().size());

        // -----------------------------------------------------------------
        // 4. MAPS & GPX FILE HANDLING (MySQL Waypoints -> .gpx XML)
        // -----------------------------------------------------------------
        System.out.println("\n>>> [4] MAPS & GPX EXPORT / PARSING (File I/O)");
        MapIntegrationService mapService = new MapIntegrationService();
        String gpxPath = mapService.exportRouteToGPX("route-1", "Ladakh Circuit");

        if (gpxPath != null) {
            System.out.println("Reading waypoints back from generated GPX file:");
            GPXParser.parseWaypoints(gpxPath).forEach(wp -> System.out.println("  - " + wp));
        }
        double dist = mapService.calculateDistanceKm(33.7595, 78.6674, 34.6853, 77.5644);
        System.out.printf("GPS Distance (Pangong Lake to Nubra Valley): %.2f km%n", dist);

        // -----------------------------------------------------------------
        // 5. PHASE 2: RIDE SAFETY CHECKLIST
        // -----------------------------------------------------------------
        System.out.println("\n>>> [5] RIDE SAFETY CHECKLIST");
        Checklist checklist = new Checklist(101);
        checklist.updateChecklistState(true, true, false);
        System.out.println("Progress: " + checklist.getProgress() + "% | Safe to travel? " + checklist.isSafeToTravel());

        checklist.updateChecklistState(true, true, true);
        System.out.println("Progress: " + checklist.getProgress() + "% | Safe to travel? " + checklist.isSafeToTravel());

        // -----------------------------------------------------------------
        // 6. PHASE 3: CREATOR, ADMIN & COMMUNITY WORKFLOW (FROM MYSQL)
        // -----------------------------------------------------------------
        System.out.println("\n>>> [6] CREATOR, ADMIN & COMMUNITY WORKFLOW (LOADED FROM DB)");
        Creator creator = Creator.getCreatorByEmail("vivek.creator@gearghats.com");
        Admin admin = Admin.getAdminByEmail("rajesh.admin@gearghats.com");

        if (creator != null && admin != null) {
            System.out.println("Loaded Creator from DB: " + creator.getName() + " | Expertise: " + creator.getExpertise());
            System.out.println("Loaded Admin from DB  : " + admin.getName() + " | Admin ID: " + admin.getAdminId());

            admin.reviewAccessRequests(creator, true);

            CommunityPost post = creator.postOnCommunity(501, "Conquered Sach Pass today!", "https://img.link/sach.jpg");
            if (post != null) {
                post.addHeart();
                post.addHeart();
                post.shareToSocials();
                admin.approveCreatorPost(post);
            }
            creator.writeBlog("Essential Spiti Valley Packing Guide", "Carry warm layers, puncture kit, and extra fuel...");

            // -----------------------------------------------------------------
            // 7. LIVE ADMIN SYSTEM ANALYTICS
            // -----------------------------------------------------------------
            System.out.println("\n>>> [7] LIVE MYSQL SYSTEM ANALYTICS");
            admin.viewSystemAnalytics();
        } else {
            System.out.println("Could not find seeded Creator/Admin in MySQL. Run the SQL seed script first.");
        }
    }}