package ggbackend.util;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

public class OTPUtility {
    private static final SecureRandom random = new SecureRandom();
    private static final Map<String, String> otpStore = new HashMap<>();

    // Generate a 6-digit OTP and store it for the email
    public static String generateOTP(String email) {
        int otp = 100000 + random.nextInt(900000);
        String otpStr = String.valueOf(otp);
        otpStore.put(email.toLowerCase(), otpStr);
        return otpStr;
    }

    // Verify OTP for a specific email
    public static boolean verifyOTP(String email, String enteredOtp) {
        if (email == null || enteredOtp == null) return false;
        String storedOtp = otpStore.get(email.toLowerCase());
        if (storedOtp != null && storedOtp.equals(enteredOtp)) {
            otpStore.remove(email.toLowerCase()); // One-time use
            return true;
        }
        return false;
    }
}