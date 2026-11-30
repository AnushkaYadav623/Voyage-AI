package com.tripsync.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * JWT Authentication Filter — intercepts every HTTP request to validate JWT tokens.
 *
 * HOW THIS WORKS (runs BEFORE your controller code):
 * 1. Client sends request with header: "Authorization: Bearer eyJhbG..."
 * 2. This filter extracts the token from the header.
 * 3. Validates the token (signature, expiration).
 * 4. Extracts the userId from the token.
 * 5. Sets the userId as the authenticated principal in Spring Security's context.
 * 6. The request continues to the controller, which can now access the userId.
 *
 * If no token is present or the token is invalid, the request continues
 * WITHOUT authentication — Spring Security will then block it if the
 * endpoint requires authentication (returning 401 via JwtAuthenticationEntryPoint).
 *
 * WHY OncePerRequestFilter:
 * Guarantees this filter runs exactly once per request, even if the request
 * is internally forwarded (e.g., error handling).
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtTokenProvider jwtTokenProvider;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            // 1. Extract token from "Authorization: Bearer <token>" header
            String token = extractTokenFromRequest(request);

            // 2. If token exists and is valid, authenticate the user
            if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
                Long userId = jwtTokenProvider.getUserIdFromToken(token);

                // 3. Create authentication with userId as principal (no DB query needed here)
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // 4. Set in SecurityContext — now the request is "authenticated"
                SecurityContextHolder.getContext().setAuthentication(authentication);
                logger.debug("Authenticated user ID: {} for URI: {}", userId, request.getRequestURI());
            }
        } catch (Exception ex) {
            logger.error("Could not set user authentication in security context", ex);
        }

        // 5. Continue the filter chain (pass request to next filter / controller)
        filterChain.doFilter(request, response);
    }

    /**
     * Extract JWT token from the Authorization header.
     * Expected format: "Bearer eyJhbGciOiJIUzI1NiJ9..."
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
