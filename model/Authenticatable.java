package ggbackend.model;

public interface Authenticatable {
    boolean login(String email, String password);
    void logout();
    void sendOTP(String email);
    boolean verifyOTP(String otp);
}
