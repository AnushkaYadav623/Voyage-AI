package com.tripsync.config;

import com.tripsync.security.JwtAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.Customizer;

/**
 * Spring Security Configuration for TripSync AI.
 *
 * WHAT THIS DOES:
 * Configures how Spring Security protects our REST API endpoints.
 *
 * KEY DECISIONS EXPLAINED:
 *
 * 1. CSRF disabled:
 *    CSRF protection is for browser-based form submissions with cookies.
 *    Our API uses JWT tokens (not cookies), so CSRF is not needed.
 *
 * 2. Session management = STATELESS:
 *    We don't store sessions on the server. Each request carries its own
 *    JWT token. This makes the backend horizontally scalable.
 *
 * 3. Public endpoints:
 *    /api/auth/register and /api/auth/login must be accessible without a token.
 *    /api/health is public for monitoring.
 *
 * 4. Everything else requires authentication:
 *    Any other /api/** endpoint requires a valid JWT token.
 *
 * NOTE: The JwtAuthenticationFilter (which reads and validates the JWT from
 * each request) will be added in Day 4. For now, public endpoints work and
 * protected endpoints return 401.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    public SecurityConfig(JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint) {
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
    }

    /**
     * SecurityFilterChain — the main security configuration.
     *
     * Spring Security 7 (Boot 4.x) requires lambda-style configuration.
     * No .and() chaining, no antMatchers() — use requestMatchers().
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Enable CORS using the CorsConfig we defined earlier
                .cors(Customizer.withDefaults())

                // Disable CSRF — we use JWT, not cookies
                .csrf(csrf -> csrf.disable())

                // Return 401 JSON (not HTML) for unauthenticated requests
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                )

                // No server-side sessions — JWT is stateless
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // Endpoint authorization rules
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/**",    // Registration and login
                                "/api/health"      // Health check
                        ).permitAll()
                        .anyRequest().authenticated()  // Everything else needs JWT
                );

        // The JwtAuthenticationFilter will be added here in Day 4:
        // .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)

        return http.build();
    }

    /**
     * BCrypt Password Encoder — hashes passwords before storing in the database.
     *
     * WHY BCrypt:
     * - Industry standard for password hashing.
     * - Includes a random salt (no two hashes of the same password are identical).
     * - Intentionally slow (makes brute-force attacks impractical).
     * - Mandated by our project spec.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * AuthenticationManager — used by AuthService to authenticate login requests.
     *
     * Spring Security's AuthenticationManager handles the actual verification
     * of credentials (email + password). We extract it from the auto-configured
     * AuthenticationConfiguration so we can use it in our AuthService.
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
