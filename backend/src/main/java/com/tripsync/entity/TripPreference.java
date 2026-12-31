package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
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
    private BigDecimal budgetMin;

    @Column(name = "max_budget", precision = 12, scale = 2)
    private BigDecimal budgetMax;

    @Column(name = "available_start_date")
    private LocalDate availableStartDate;

    @Column(name = "available_end_date")
    private LocalDate availableEndDate;

    @Column(name = "food_preferences", length = 500)
    private String foodPreferences;

    @Column(name = "shopping_preferences", length = 500)
    private String shoppingPreferences;

    @Column(name = "needs_alone_time")
    private boolean needsAloneTime;

    @Column(name = "accommodation_preferences", length = 500)
    private String accommodationPreferences;

    @Column(name = "transportation_preferences", length = 500)
    private String transportationPreferences;

    @OneToMany(mappedBy = "preference", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PreferenceDateRange> dateRanges = new ArrayList<>();

    @OneToMany(mappedBy = "preference", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PreferenceDestination> preferredDestinations = new ArrayList<>();

    @OneToMany(mappedBy = "preference", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PreferenceInterest> interests = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "preference_activities", joinColumns = @JoinColumn(name = "preference_id"))
    @Column(name = "activity", nullable = false, length = 100)
    @Builder.Default
    private List<String> activities = new ArrayList<>();

    public BigDecimal getMinBudget() {
        return budgetMin;
    }

    public void setMinBudget(BigDecimal minBudget) {
        this.budgetMin = minBudget;
    }

    public BigDecimal getMaxBudget() {
        return budgetMax;
    }

    public void setMaxBudget(BigDecimal maxBudget) {
        this.budgetMax = maxBudget;
    }

    public List<PreferenceDestination> getDestinations() {
        return preferredDestinations;
    }

    public void setDestinations(List<PreferenceDestination> destinations) {
        this.preferredDestinations = destinations;
    }

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
