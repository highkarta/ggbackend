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
import ggbackend.service.RouteService;
import ggbackend.util.ConcurrencyManager;
import ggbackend.util.DBConnection;
import ggbackend.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final RiderDAO riderDAO = new RiderDAOImpl();
    private static final RouteDAO routeDAO = new RouteDAOImpl();
    private static final CustomBikeDAO bikeDAO = new CustomBikeDAOImpl();
    private static final RouteService routeService = new RouteService();
    private static final AuthService authService = new AuthService();

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("         GEAR & GHATS - INTERACTIVE BACKEND CLI           ");
        System.out.println("==========================================================");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");
            System.out.println();

            switch (choice) {
                case 1 -> showAllUsers();
                case 2 -> showAllRiders();
                case 3 -> addNewRider();
                case 4 -> updateRiderLicense();
                case 5 -> deleteRider();
                case 6 -> loginUser();
                case 7 -> showAllRoutes();
                case 8 -> showTopRatedRoutes();
                case 9 -> showRoutesByDifficulty();
                case 10 -> manageBikeGarage();
                case 11 -> runSafetyChecklist();
                case 12 -> runCreatorAdminWorkflow();
                case 13 -> showSystemAnalytics();
                case 14 -> runConcurrencyDemo();
                case 0 -> {
                    running = false;
                    ConcurrencyManager.shutdown();
                    System.out.println("ThreadPool shut down. Exiting Gear & Ghats Backend.");
                }
                default -> System.out.println("Invalid choice. Please select a number from the menu.");
            }
        }
        scanner.close();
    }

    private static void printMenu() {
        System.out.println("\n---------------------- MAIN MENU -------------------------");
        System.out.println(" [USERS & RIDERS]");
        System.out.println("  1. Show All Users (Riders, Creators & Admins)");
        System.out.println("  2. Show All Riders (with License Numbers)");
        System.out.println("  3. Add New Rider");
        System.out.println("  4. Update Rider License");
        System.out.println("  5. Delete Rider by Rider ID");
        System.out.println("  6. Login & Async OTP Verification");
        System.out.println(" [ROUTES, GARAGE & SAFETY]");
        System.out.println("  7. Show All Routes");
        System.out.println("  8. Filter Top-Rated Routes (Parallel Streams)");
        System.out.println("  9. Group Routes by Difficulty (Parallel Streams)");
        System.out.println(" 10. Custom Bike Garage (View / Add Bike)");
        System.out.println(" 11. Pre-Ride Safety Checklist");
        System.out.println(" [CREATOR, ADMIN & CONCURRENCY]");
        System.out.println(" 12. Creator & Admin Moderation Workflow");
        System.out.println(" 13. Live MySQL System Analytics");
        System.out.println(" 14. Multithreading & Concurrency Live Demo");
        System.out.println("  0. Exit");
        System.out.println("----------------------------------------------------------");
    }

    private static void showAllUsers() {
        String sql = "SELECT user_id, name, email, role, level, exp_points FROM users ORDER BY user_id";
        System.out.println(">>> ALL REGISTERED USERS");
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            System.out.printf("%-5s | %-20s | %-30s | %-9s | %-5s | %-6s%n",
                    "ID", "Name", "Email", "Role", "Lvl", "EXP");
            System.out.println("-----------------------------------------------------------------------------------------");

            int totalUsers = 0;
            int riderCount = 0;
            int creatorCount = 0;
            int adminCount = 0;

            while (rs.next()) {
                totalUsers++;
                String role = rs.getString("role");

                if ("RIDER".equalsIgnoreCase(role)) {
                    riderCount++;
                } else if ("CREATOR".equalsIgnoreCase(role)) {
                    creatorCount++;
                } else if ("ADMIN".equalsIgnoreCase(role)) {
                    adminCount++;
                }

                System.out.printf("%-5d | %-20s | %-30s | %-9s | %-5d | %-6d%n",
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        role,
                        rs.getInt("level"),
                        rs.getInt("exp_points"));
            }

            System.out.println("-----------------------------------------------------------------------------------------");
            System.out.println("Total Users : " + totalUsers);
            System.out.printf("  -> Riders   : %d%n", riderCount);
            System.out.printf("  -> Creators : %d%n", creatorCount);
            System.out.printf("  -> Admins   : %d%n", adminCount);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private static void showAllRiders() {
        List<Rider> riders = riderDAO.getAllRiders();
        System.out.println(">>> ALL RIDERS (" + riders.size() + " found)");
        System.out.printf("%-8s | %-7s | %-20s | %-28s | %-18s | %-4s%n",
                "RiderID", "UserID", "Name", "Email", "License No", "Lvl");
        System.out.println("---------------------------------------------------------------------------------------------------");
        for (Rider r : riders) {
            System.out.printf("%-8d | %-7d | %-20s | %-28s | %-18s | %-4d%n",
                    r.getRiderId(), r.getUserId(), r.getName(), r.getEmail(), r.getLicenseNo(), r.getLevel());
        }
    }

    private static void addNewRider() {
        System.out.println(">>> ADD NEW RIDER");
        String name = readLine("Full Name        : ");
        String email = readLine("Email (e.g. name@gmail.com): ");
        String rawPass = readLine("Password         : ");
        String licenseNo = readLine("License Number   : ");

        String hashedPass = PasswordUtil.hashPassword(rawPass);
        System.out.println("Encrypted Password (ASCII +5): " + hashedPass);

        Rider newRider = new Rider(0, name, email, hashedPass, true, 1, 100, 0, licenseNo);
        riderDAO.addRider(newRider);
        authService.sendRideAlertAsync(email, "Welcome to Gear & Ghats, " + name + "!");
    }

    private static void updateRiderLicense() {
        System.out.println(">>> UPDATE RIDER LICENSE");
        int riderId = readInt("Enter Rider ID       : ");
        String newLicense = readLine("Enter New License No : ");

        boolean updated = riderDAO.updateLicense(riderId, newLicense);
        System.out.println(updated ? "License updated successfully." : "Rider ID not found.");
    }

    private static void deleteRider() {
        System.out.println(">>> DELETE RIDER");
        int riderId = readInt("Enter Rider ID to delete: ");

        boolean deleted = riderDAO.deleteRider(riderId);
        System.out.println(deleted ? "Rider deleted successfully." : "No rider found with that Rider ID.");
    }

    private static void loginUser() {
        System.out.println(">>> LOGIN & ASYNC OTP VERIFICATION");
        String email = readLine("Email    : ");
        String password = readLine("Password : ");

        try {
            authService.authenticate(email, password);
            CompletableFuture<Void> otpTask = authService.sendOTPAsync(email);
            CompletableFuture<Void> alertTask = authService.sendRideAlertAsync(email, "New login detected.");
            CompletableFuture.allOf(otpTask, alertTask).join();
            authService.logout();
        } catch (AuthenticationException e) {
            System.out.println("Login Failed -> " + e.getMessage());
        }
    }

    private static void showAllRoutes() {
        List<Route> routes = routeDAO.getAllRoutes();
        System.out.println(">>> ALL ROUTES (" + routes.size() + " found)");
        for (Route r : routes) {
            System.out.printf("  - [%-8s] %-22s | %-10s | %-12s | %6.1f km | %.1f★ | %,d riders%n",
                    r.getRouteId(), r.getTitle(), r.getTerrain(), r.getDifficulty(),
                    r.getDistanceKm(), r.getRating(), r.getRidersCount());
        }
    }

    private static void showTopRatedRoutes() {
        double minRating = readDouble("Enter minimum rating (e.g. 4.8): ");
        List<Route> topRoutes = routeService.getTopRatedRoutesParallel(minRating);

        System.out.println(">>> TOP RATED ROUTES (>= " + minRating + "★) [Parallel Stream]");
        if (topRoutes.isEmpty()) {
            System.out.println("No routes match that rating.");
            return;
        }
        topRoutes.forEach(r ->
                System.out.printf("  - %-22s | %-10s | %.1f★ | %,d riders%n",
                        r.getTitle(), r.getTerrain(), r.getRating(), r.getRidersCount())
        );
    }

    private static void showRoutesByDifficulty() {
        System.out.println(">>> ROUTES GROUPED BY DIFFICULTY [Parallel Concurrent Map]");
        Map<String, List<Route>> grouped = routeService.groupRoutesByDifficultyParallel();
        grouped.forEach((diff, list) -> {
            System.out.println("  [" + diff + "] (" + list.size() + " routes)");
            list.forEach(r -> System.out.println("     - " + r.getTitle() + " (" + r.getTerrain() + ")"));
        });
    }

    private static void manageBikeGarage() {
        System.out.println(">>> CUSTOM BIKE GARAGE");
        System.out.println("  1. View All Bikes");
        System.out.println("  2. Add New Bike");
        int subChoice = readInt("Choose option: ");

        if (subChoice == 1) {
            List<Bike> bikes = bikeDAO.getAllBikes();
            System.out.println("Total Bikes: " + bikes.size());
            bikes.forEach(b -> System.out.println("  - [#" + b.getBikeId() + "] " + b.getSpecSheet()));
        } else if (subChoice == 2) {
            String brand = readLine("Brand (e.g. Royal Enfield) : ");
            String model = readLine("Model (e.g. Himalayan 450) : ");
            int cc = readInt("Displacement (cc)          : ");
            String mods = readLine("Custom Mods                : ");
            bikeDAO.addBike(new Bike(0, brand, model, cc, mods));
            System.out.println("Bike added to database!");
        } else {
            System.out.println("Invalid garage option.");
        }
    }

    private static void runSafetyChecklist() {
        System.out.println(">>> PRE-RIDE SAFETY CHECKLIST");
        boolean bikeOk = readLine("Bike check completed? (y/n)  : ").equalsIgnoreCase("y");
        boolean riderOk = readLine("Rider gear ready? (y/n)      : ").equalsIgnoreCase("y");
        boolean legalOk = readLine("Legal docs carried? (y/n)    : ").equalsIgnoreCase("y");

        Checklist checklist = new Checklist(101);
        checklist.updateChecklistState(bikeOk, riderOk, legalOk);
        System.out.println("Checklist Progress : " + checklist.getProgress() + "%");
        System.out.println("Safe to Travel?    : " + (checklist.isSafeToTravel() ? "YES - Ready to Ride!" : "NO - Complete all checks first."));
    }

    private static void runCreatorAdminWorkflow() {
        System.out.println(">>> CREATOR & ADMIN MODERATION WORKFLOW");
        String creatorEmail = readLine("Creator Email (Enter for vivek.creator@gmail.com): ");
        if (creatorEmail.isEmpty()) creatorEmail = "vivek.creator@gmail.com";

        String adminEmail = readLine("Admin Email   (Enter for rajesh.admin@gmail.com) : ");
        if (adminEmail.isEmpty()) adminEmail = "rajesh.admin@gmail.com";

        Creator creator = Creator.getCreatorByEmail(creatorEmail);
        Admin admin = Admin.getAdminByEmail(adminEmail);

        if (creator == null || admin == null) {
            System.out.println("Creator or Admin not found in MySQL. Check the seeded emails.");
            return;
        }

        System.out.println("Loaded Creator: " + creator.getName() + " | Expertise: " + creator.getExpertise()
                + " | Status: " + creator.getCreatorStatus());
        System.out.println("Loaded Admin  : " + admin.getName() + " (Admin #" + admin.getAdminId() + ")");

        boolean approve = readLine("Approve creator access? (y/n): ").equalsIgnoreCase("y");
        admin.reviewAccessRequests(creator, approve);

        if (approve) {
            String postText = readLine("Enter community post caption: ");
            CommunityPost post = creator.postOnCommunity(501, postText, "https://img.link/ride.jpg");
            if (post != null) {
                post.addHeart();
                post.shareToSocials();
                admin.approveCreatorPost(post);
            }
            String blogTitle = readLine("Enter blog title: ");
            creator.writeBlog(blogTitle, "Detailed ride tips, weather advisory, and fuel stops...");
        }
    }

    private static void showSystemAnalytics() {
        Admin admin = Admin.getAdminByEmail("rajesh.admin@gmail.com");
        if (admin == null) {
            admin = new Admin();
        }
        admin.viewSystemAnalytics();
    }

    private static void runConcurrencyDemo() {
        System.out.println(">>> MULTITHREADING & CONCURRENCY DEMO (ExecutorService + Parallel Streams)");
        long startTime = System.currentTimeMillis();

        CompletableFuture<Void> otpTask = authService.sendOTPAsync("arjun.rider@gmail.com");
        CompletableFuture<Void> alertTask = authService.sendRideAlertAsync("arjun.rider@gmail.com", "Weather clear on Leh-Manali Highway.");

        CompletableFuture<List<Route>> parallelRoutesTask = CompletableFuture.supplyAsync(() -> {
            String threadName = Thread.currentThread().getName();
            System.out.println("[" + threadName + "] Running parallel route filtering & grouping...");
            List<Route> topRoutes = routeService.getTopRatedRoutesParallel(4.7);
            routeService.groupRoutesByDifficultyParallel();
            System.out.println("[" + threadName + "] Parallel route processing finished (" + topRoutes.size() + " top routes).");
            return topRoutes;
        }, ConcurrencyManager.getExecutor());

        CompletableFuture<List<Rider>> asyncRidersTask = CompletableFuture.supplyAsync(() -> {
            String threadName = Thread.currentThread().getName();
            System.out.println("[" + threadName + "] Fetching riders asynchronously from MySQL...");
            List<Rider> riders = riderDAO.getAllRiders();
            System.out.println("[" + threadName + "] Loaded " + riders.size() + " riders.");
            return riders;
        }, ConcurrencyManager.getExecutor());

        CompletableFuture.allOf(otpTask, alertTask, parallelRoutesTask, asyncRidersTask).join();

        long elapsed = System.currentTimeMillis() - startTime;
        System.out.println("All concurrent tasks finished in " + elapsed + " ms.");
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Double.parseDouble(input);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid decimal number.");
            }
        }
    }
}