package com.tripsync.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT Token Provider — creates, validates, and parses JSON Web Tokens.
 *
 * WHAT IS JWT (JSON Web Token)?
 * A compact, URL-safe token that carries claims (like user ID, email).
 * The server signs it with a secret key, so it can verify the token later
 * without storing session data in the database.
 *
 * HOW IT WORKS IN OUR APP:
 * 1. User logs in → AuthService calls generateToken(userId, email).
 * 2. JWT is returned to the frontend.
 * 3. Frontend sends JWT in "Authorization: Bearer <token>" header.
 * 4. JwtAuthenticationFilter (Day 4) calls validateToken() and getUserIdFromToken().
 * 5. If valid, the user is authenticated for that request.
 *
 * JWT STRUCTURE: header.payload.signature
 * - Header: algorithm (HS256) + type (JWT)
 * - Payload: claims (sub=userId, email, iat, exp)
 * - Signature: HMAC-SHA256(header + payload, secretKey)
 *
 * KEY ANNOTATIONS:
 * - @Component: Makes this a Spring-managed bean (can be @Autowired).
 * - @Value: Injects values from application.yml.
 */
@Component
public class JwtTokenProvider {

    private static final Logger logger = LoggerFactory.getLogger(JwtTokenProvider.class);

    private final SecretKey key;
    private final long jwtExpirationMs;

    /**
     * Constructor — initializes the signing key from the configured secret.
     *
     * WHY SecretKey INSTEAD OF String:
     * JJWT 0.12+ requires a proper cryptographic key object.
     * We convert our string secret into an HMAC-SHA key.
     * The secret must be at least 256 bits (32 characters) for HS256.
     */
    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.jwt.expiration-ms}") long jwtExpirationMs) {
        this.key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.jwtExpirationMs = jwtExpirationMs;
    }

    /**
     * Generate a JWT token for the given user.
     *
     * @param userId the user's database ID (stored as the "subject" claim)
     * @param email  the user's email (stored as a custom claim)
     * @return the signed JWT token string
     */
    public String generateToken(Long userId, String email) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .subject(String.valueOf(userId))     // "sub" claim = user ID
                .claim("email", email)               // custom claim
                .issuedAt(now)                        // "iat" claim
                .expiration(expiryDate)               // "exp" claim
                .signWith(key)                        // sign with our secret key
                .compact();                           // build the token string
    }

    /**
     * Extract the user ID from a JWT token.
     * The user ID is stored in the "subject" (sub) claim.
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.parseLong(claims.getSubject());
    }

    /**
     * Extract the email from a JWT token.
     */
    public String getEmailFromToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.get("email", String.class);
    }

    /**
     * Validate a JWT token — checks signature, expiration, and structure.
     *
     * @param token the JWT token string to validate
     * @return true if the token is valid, false otherwise
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (SecurityException ex) {
            logger.error("Invalid JWT signature: {}", ex.getMessage());
        } catch (MalformedJwtException ex) {
            logger.error("Invalid JWT token: {}", ex.getMessage());
        } catch (ExpiredJwtException ex) {
            logger.error("Expired JWT token: {}", ex.getMessage());
        } catch (UnsupportedJwtException ex) {
            logger.error("Unsupported JWT token: {}", ex.getMessage());
        } catch (IllegalArgumentException ex) {
            logger.error("JWT claims string is empty: {}", ex.getMessage());
        }
        return false;
    }
}
