package com.tripsync.repository;

import com.tripsync.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * UserRepository — Data access layer for the 'users' table.
 *
 * WHAT THIS DOES:
 * Spring Data JPA automatically implements this interface at runtime.
 * You get CRUD operations (save, findById, findAll, delete, etc.) for free.
 * We only need to declare custom query methods here.
 *
 * HOW SPRING DATA JPA WORKS:
 * - JpaRepository<User, Long> means: manage 'User' entities with 'Long' primary key.
 * - Method names like 'findByEmail' are auto-implemented by Spring based on naming convention.
 * - 'findByEmail' → generates: SELECT * FROM users WHERE email = ?
 * - 'existsByEmail' → generates: SELECT COUNT(*) > 0 FROM users WHERE email = ?
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Find a user by their email address.
     * Used during login to look up the user, and during registration to check duplicates.
     *
     * @param email the email to search for
     * @return Optional containing the user if found, empty otherwise
     */
    Optional<User> findByEmail(String email);

    /**
     * Check if a user with the given email already exists.
     * Used during registration to prevent duplicate accounts.
     *
     * @param email the email to check
     * @return true if a user with this email exists
     */
    boolean existsByEmail(String email);
}
