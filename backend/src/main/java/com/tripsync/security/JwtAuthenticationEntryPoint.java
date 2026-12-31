package com.tripsync.security;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * JWT Authentication Entry Point.
 *
 * WHAT THIS DOES:
 * When an unauthenticated user tries to access a protected endpoint,
 * Spring Security calls this class to send a 401 Unauthorized response.
 *
 * Without this, Spring Security would redirect to a login page (HTML)
 * which makes no sense for a REST API.
 *
 * WHEN IS THIS TRIGGERED:
 * - User hits a protected endpoint without a JWT token.
 * - User hits a protected endpoint with an invalid/expired JWT.
 * - Basically: "you need to log in first."
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"success\":false,\"message\":\"Unauthorized - Please login to access this resource\",\"status\":401}"
        );
    }
}
