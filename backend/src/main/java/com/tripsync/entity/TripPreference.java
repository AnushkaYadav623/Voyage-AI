package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * TripPreference Entity — maps to 'trip_preferences' table.
 *
 * Each member submits ONE set of preferences per trip.
 * UNIQUE(trip_id, user_id) ensures no duplicate preference submissions.
 *
 * CascadeType.ALL + orphanRemoval = true means:
 * - When we save a preference, its date ranges, destinations, interests are auto-saved.
 * - When we update and remove items from the lists, old records are auto-deleted.
 */
@Entity
@Table(name = "trip_preferences",
        uniqueConstraints = @UniqueConstraint(columnNames = {"trip_id", "user_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "min_budget", precision = 12, scale = 2)
    private BigDecimal minBudget;

    @Column(name = "max_budget", precision = 12, scale = 2)
    private BigDecimal maxBudget;

    @Column(name = "travel_pace", length = 16)
    private String travelPace;

    @Column(name = "food_preferences", length = 500)
    private String foodPreferences;

    @Column(name = "accommodation_preferences", length = 500)
    private String accommodationPreferences;

    @Column(name = "transportation_preferences", length = 500)
    private String transportationPreferences;

    @OneToMany(mappedBy = "preference", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PreferenceDateRange> dateRanges = new ArrayList<>();

    @OneToMany(mappedBy = "preference", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PreferenceDestination> destinations = new ArrayList<>();

    @OneToMany(mappedBy = "preference", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PreferenceInterest> interests = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
