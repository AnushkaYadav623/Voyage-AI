package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * User Entity — maps to the 'users' table in MySQL.
 *
 * WHAT THIS REPRESENTS:
 * Every person who registers on TripSync AI becomes a User.
 * Users can create trips, join trips, submit preferences, vote, etc.
 *
 * KEY ANNOTATIONS EXPLAINED:
 * - @Entity: Tells Hibernate this class maps to a database table.
 * - @Table(name = "users"): Specifies the exact table name in MySQL.
 * - @Id + @GeneratedValue: 'id' is the primary key, auto-incremented by MySQL.
 * - @Column(unique = true): Ensures no two users can share the same email.
 * - @CreationTimestamp / @UpdateTimestamp: Hibernate automatically sets these.
 * - @Data (Lombok): Auto-generates getters, setters, toString, equals, hashCode.
 * - @NoArgsConstructor / @AllArgsConstructor: Auto-generates constructors.
 * - @Builder: Enables the builder pattern (User.builder().name("...").build()).
 */
@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "profile_image_url", length = 500)
    private String profileImageUrl;

    @Column(name = "status_tag", length = 48)
    private String statusTag;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
