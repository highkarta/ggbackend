package ggbackend.util;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthUtil {

    private static final SecureRandom RANDOM =
        new SecureRandom();

    private static final long SESSION_DURATION =
        24L * 60 * 60 * 1000;

    private static final Map<String, Session> sessions =
        new ConcurrentHashMap<>();

    private AuthUtil() {
    }

    private record Session(
        int userId,
        long expiresAt
    ) {}

    // ==========================================
    // CREATE SESSION TOKEN
    // ==========================================

    public static String createToken(int userId) {

        long now = System.currentTimeMillis();

        sessions.entrySet().removeIf(
            entry -> entry.getValue().expiresAt() <= now
        );

        byte[] bytes = new byte[32];

        RANDOM.nextBytes(bytes);

        String token = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes);

        sessions.put(
            token,
            new Session(
                userId,
                now + SESSION_DURATION
            )
        );

        return token;
    }

    // ==========================================
    // VERIFY TOKEN AND RETURN USER ID
    // ==========================================

    public static Integer getUserId(
        String authorizationHeader
    ) {

        if (authorizationHeader == null ||
            !authorizationHeader.startsWith("Bearer ")) {

            return null;
        }

        String token =
            authorizationHeader.substring(7).trim();

        Session session = sessions.get(token);

        if (session == null) {
            return null;
        }

        if (System.currentTimeMillis() >=
            session.expiresAt()) {

            sessions.remove(token);

            return null;
        }

        return session.userId();
    }

    // ==========================================
    // LOGOUT AND INVALIDATE TOKEN
    // ==========================================

    public static void invalidateToken(
        String authorizationHeader
    ) {

        if (authorizationHeader == null ||
            !authorizationHeader.startsWith("Bearer ")) {

            return;
        }

        String token =
            authorizationHeader.substring(7).trim();

        sessions.remove(token);
    }

    // ==========================================
    // VERIFY SESSION COOKIE
    // ==========================================
    
    public static Integer getUserIdFromCookie(String token) {
    
        if (token == null || token.isBlank()) {
            return null;
        }
    
        return getUserId("Bearer " + token);
    }
    
    // ==========================================
    // INVALIDATE SESSION COOKIE
    // ==========================================
    
    public static void invalidateCookie(String token) {
    
        if (token == null || token.isBlank()) {
            return;
        }
    
        invalidateToken("Bearer " + token);
    }
    }