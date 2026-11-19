package ggbackend.util;

public class PasswordUtil {
    private static final int SHIFT = 5;

    // Shift every character's ASCII value forward by 5
    public static String hashPassword(String password) {
        if (password == null) return null;
        StringBuilder shifted = new StringBuilder();
        for (char c : password.toCharArray()) {
            shifted.append((char) (c + SHIFT));
        }
        return shifted.toString();
    }

    // Verify by shifting the entered password and comparing with the stored value
    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) return false;
        return hashPassword(rawPassword).equals(storedHash);
    }
}