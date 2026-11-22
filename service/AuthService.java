package ggbackend.service;

import ggbackend.exception.AuthenticationException;
import ggbackend.model.Authenticatable;
import ggbackend.util.DBConnection;
import ggbackend.util.OTPUtility;
import ggbackend.util.PasswordUtil;
import ggbackend.util.ConcurrencyManager;
import java.util.concurrent.CompletableFuture;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthService implements Authenticatable {
    private String currentUserEmail;

    @Override
    public boolean login(String email, String password) {
        String sql = "SELECT password_hash, is_active FROM users WHERE email = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    boolean isActive = rs.getBoolean("is_active");

                    if (isActive && PasswordUtil.verifyPassword(password, storedHash)) {
                        this.currentUserEmail = email;
                        System.out.println("Login successful for: " + email);
                        return true;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        System.out.println("Login failed for: " + email);
        return false;
    }

    // Strict login helper that throws your custom AuthenticationException
    public void authenticate(String email, String password) throws AuthenticationException {
        if (!login(email, password)) {
            throw new AuthenticationException("Invalid email or password for: " + email);
        }
    }

    @Override
    public void logout() {
        if (currentUserEmail != null) {
            System.out.println("Logged out: " + currentUserEmail);
            currentUserEmail = null;
        }
    }

    @Override
    public void sendOTP(String email) {
        this.currentUserEmail = email;
        String otp = OTPUtility.generateOTP(email);
        // Simulated email dispatch for console testing
        System.out.println("[OTP Service] Sent OTP " + otp + " to " + email);
    }

    @Override
    public boolean verifyOTP(String otp) {
        if (currentUserEmail == null) {
            System.out.println("No active OTP session.");
            return false;
        }
        boolean valid = OTPUtility.verifyOTP(currentUserEmail, otp);
        System.out.println(valid ? "OTP verified successfully!" : "Invalid OTP.");
        return valid;
    }

    public String getCurrentUserEmail() {
        return currentUserEmail;
    }
    public CompletableFuture<Void> sendOTPAsync(String email) {
        return CompletableFuture.runAsync(() -> {
            String threadName = Thread.currentThread().getName();
            System.out.println("[" + threadName + "] Dispatching async OTP to " + email + "...");
            sendOTP(email);
            System.out.println("[" + threadName + "] OTP delivered to " + email);
        }, ConcurrencyManager.getExecutor());
    }

    public CompletableFuture<Void> sendRideAlertAsync(String email, String message) {
        return CompletableFuture.runAsync(() -> {
            String threadName = Thread.currentThread().getName();
            try {
                Thread.sleep(400);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.out.println("[" + threadName + "] Alert sent to " + email + ": " + message);
        }, ConcurrencyManager.getExecutor());
    }
}