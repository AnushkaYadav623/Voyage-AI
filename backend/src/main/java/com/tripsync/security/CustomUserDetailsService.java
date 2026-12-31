package com.tripsync.security;

import com.tripsync.entity.User;
import com.tripsync.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Custom UserDetailsService — loads user details from MySQL for Spring Security.
 *
 * WHAT THIS DOES:
 * When a user tries to log in, Spring Security needs to look up the user
 * and their password from the database. This service tells Spring Security
 * HOW to find users — by querying our UserRepository.
 *
 * HOW IT CONNECTS:
 * 1. User sends POST /api/auth/login with email + password.
 * 2. AuthenticationManager calls this service's loadUserByUsername(email).
 * 3. This service queries MySQL for the user with that email.
 * 4. Spring Security compares the submitted password with the stored BCrypt hash.
 * 5. If matched → authentication succeeds.
 *
 * NOTE: Spring Security uses "username" terminology, but we use email as
 * the unique identifier for login. So loadUserByUsername() receives an email.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Load user by email (Spring Security calls this "username").
     *
     * @param email the user's email address
     * @return UserDetails object that Spring Security uses for authentication
     * @throws UsernameNotFoundException if no user found with the given email
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found with email: " + email));

        // Build a Spring Security UserDetails object from our User entity.
        // - email is used as the "username"
        // - password is the BCrypt hash stored in the database
        // - authorities are empty for now (we'll add roles if needed later)
        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                Collections.emptyList()   // No roles/authorities for now
        );
    }
}
