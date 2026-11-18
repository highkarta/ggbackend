package ggbackend.model;

public interface Authenticatable { //[cite: 1]
    boolean login(String email, String password); //[cite: 1]
    void logout(); //[cite: 1]
    void sendOTP(String email); //[cite: 1]
    boolean verifyOTP(String otp); //[cite: 1]
}