package otp_service.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;

import java.util.Date;

public class JwtUtil {
    private static final String SECRET = "your-secret-key-for-jwt-token-generation-2024";
    private static final long EXPIRATION = 3600000;
    
    public static String generateToken(String username, String role) {
        return JWT.create()
            .withSubject(username)
            .withClaim("role", role)
            .withIssuedAt(new Date())
            .withExpiresAt(new Date(System.currentTimeMillis() + EXPIRATION))
            .sign(Algorithm.HMAC256(SECRET));
    }
    
    public static String extractUsername(String token) {
        DecodedJWT decoded = JWT.require(Algorithm.HMAC256(SECRET))
            .build()
            .verify(token);
        return decoded.getSubject();
    }
    
    public static String extractRole(String token) {
        DecodedJWT decoded = JWT.require(Algorithm.HMAC256(SECRET))
            .build()
            .verify(token);
        return decoded.getClaim("role").asString();
    }
    
    public static boolean validateToken(String token) {
        try {
            DecodedJWT decoded = JWT.require(Algorithm.HMAC256(SECRET))
                .build()
                .verify(token);
            return decoded.getExpiresAt().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }
}
