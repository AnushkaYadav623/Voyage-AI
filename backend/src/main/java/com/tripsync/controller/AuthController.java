package com.tripsync.controller;

import com.tripsync.dto.request.LoginRequest;
import com.tripsync.dto.request.RegisterRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.AuthResponse;
import com.tripsync.service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication Controller — handles registration and login endpoints.
 *
 * ENDPOINTS:
 *   POST /api/auth/register  → Create a new user account
 *   POST /api/auth/login     → Authenticate and get JWT token
 *
 * Both endpoints are PUBLIC (no JWT required) — configured in SecurityConfig.
 *
 * KEY ANNOTATIONS EXPLAINED:
 * - @RestController: Combines @Controller + @ResponseBody.
 *   Every method returns JSON directly (not a view/HTML page).
 * - @RequestMapping("/api/auth"): Base path for all methods in this controller.
 * - @Valid: Triggers validation on the request DTO. If validation fails,
 *   MethodArgumentNotValidException is thrown → GlobalExceptionHandler → 400 error.
 * - @RequestBody: Tells Spring to parse the JSON request body into the DTO.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * POST /api/auth/register
     *
     * Register a new user account.
     *
     * Request body:
     * {
     *   "name": "Himanshu Thakur",
     *   "email": "himanshu@example.com",
     *   "password": "myPassword123"
     * }
     *
     * Success response (201 Created):
     * {
     *   "success": true,
     *   "message": "User registered successfully",
     *   "data": {
     *     "token": "eyJhbGciOiJIUzI1NiJ9...",
     *     "tokenType": "Bearer",
     *     "user": {
     *       "id": 1,
     *       "name": "Himanshu Thakur",
     *       "email": "himanshu@example.com",
     *       "profileImageUrl": null,
     *       "statusTag": null,
     *       "createdAt": "2026-11-29T16:00:00"
     *     }
     *   }
     * }
     *
     * Error responses:
     * - 400: Validation errors (name/email/password invalid)
     * - 409: Email already exists
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        logger.debug("Registration request for email: {}", request.getEmail());
        AuthResponse authResponse = authService.register(request);
        return new ResponseEntity<>(
                ApiResponse.success("User registered successfully", authResponse),
                HttpStatus.CREATED
        );
    }

    /**
     * POST /api/auth/login
     *
     * Authenticate user and return JWT token.
     *
     * Request body:
     * {
     *   "email": "himanshu@example.com",
     *   "password": "myPassword123"
     * }
     *
     * Success response (200 OK):
     * {
     *   "success": true,
     *   "message": "Login successful",
     *   "data": {
     *     "token": "eyJhbGciOiJIUzI1NiJ9...",
     *     "tokenType": "Bearer",
     *     "user": { ... }
     *   }
     * }
     *
     * Error responses:
     * - 400: Validation errors
     * - 401: Invalid email or password
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        logger.debug("Login request for email: {}", request.getEmail());
        AuthResponse authResponse = authService.login(request);
        return ResponseEntity.ok(
                ApiResponse.success("Login successful", authResponse)
        );
    }
}
