package com.tripsync.service;

import com.tripsync.dto.request.LoginRequest;
import com.tripsync.dto.request.RegisterRequest;
import com.tripsync.dto.response.AuthResponse;
import com.tripsync.dto.response.UserResponse;
import com.tripsync.entity.User;
import com.tripsync.exception.DuplicateResourceException;
import com.tripsync.exception.UnauthorizedException;
import com.tripsync.repository.UserRepository;
import com.tripsync.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Authentication Service — handles user registration and login.
 *
 * WHAT THIS DOES:
 * Contains the business logic for creating new user accounts
 * and authenticating existing users.
 *
 * REGISTRATION FLOW:
 * 1. Check if email already exists → throw DuplicateResourceException if so.
 * 2. Hash the password with BCrypt.
 * 3. Save the new user to MySQL.
 * 4. Generate a JWT token.
 * 5. Return the token + user info.
 *
 * LOGIN FLOW:
 * 1. Use AuthenticationManager to verify email + password.
 * 2. If credentials are wrong → throw UnauthorizedException.
 * 3. Look up the user from the database.
 * 4. Generate a JWT token.
 * 5. Return the token + user info.
 *
 * KEY ANNOTATIONS:
 * - @Service: Makes this a Spring-managed service bean.
 * - Constructor injection: All dependencies are injected via constructor
 *   (preferred over @Autowired on fields for testability).
 */
@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authenticationManager = authenticationManager;
    }

    /**
     * Register a new user.
     *
     * @param request the registration data (name, email, password)
     * @return AuthResponse containing JWT token and user info
     * @throws DuplicateResourceException if email already exists
     */
    public AuthResponse register(RegisterRequest request) {
        // 1. Check for duplicate email
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("User", "email", request.getEmail());
        }

        // 2. Create the User entity with hashed password
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))  // BCrypt hash
                .build();

        // 3. Save to MySQL
        User savedUser = userRepository.save(user);
        logger.info("New user registered: {} (ID: {})", savedUser.getEmail(), savedUser.getId());

        // 4. Generate JWT token
        String token = jwtTokenProvider.generateToken(savedUser.getId(), savedUser.getEmail());

        // 5. Build and return the response
        return AuthResponse.builder()
                .token(token)
                .user(mapToUserResponse(savedUser))
                .build();
    }

    /**
     * Authenticate an existing user (login).
     *
     * @param request the login data (email, password)
     * @return AuthResponse containing JWT token and user info
     * @throws UnauthorizedException if credentials are invalid
     */
    public AuthResponse login(LoginRequest request) {
        try {
            // 1. Spring Security verifies email + password against the database
            //    It uses CustomUserDetailsService to load the user,
            //    then BCrypt to compare passwords.
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException("Invalid email or password");
        }

        // 2. If authentication succeeded, look up the user
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        logger.info("User logged in: {} (ID: {})", user.getEmail(), user.getId());

        // 3. Generate JWT token
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail());

        // 4. Build and return the response
        return AuthResponse.builder()
                .token(token)
                .user(mapToUserResponse(user))
                .build();
    }

    /**
     * Convert a User entity to a UserResponse DTO.
     * This ensures the password is NEVER sent to the client.
     */
    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .profileImageUrl(user.getProfileImageUrl())
                .statusTag(user.getStatusTag())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
