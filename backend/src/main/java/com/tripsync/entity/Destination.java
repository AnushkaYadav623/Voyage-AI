package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Destination Entity — stores AI-recommended destinations.
 *
 * When the AI service analyzes group preferences and recommends destinations,
 * each recommendation is stored here for reference, voting, and selection.
 */
@Entity
@Table(name = "destinations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Destination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 100)
    private String country;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "estimated_cost_per_person", precision = 12, scale = 2)
    private BigDecimal estimatedCostPerPerson;

    @Column(name = "budget_compatibility", length = 50)
    private String budgetCompatibility;

    @Column(name = "interest_compatibility", length = 50)
    private String interestCompatibility;

    @Column(name = "accommodation_suggestions", columnDefinition = "TEXT")
    private String accommodationSuggestions;

    @Column(name = "attraction_suggestions", columnDefinition = "TEXT")
    private String attractionSuggestions;

    @Column(name = "food_suggestions", columnDefinition = "TEXT")
    private String foodSuggestions;

    @Column(name = "transportation_suggestions", columnDefinition = "TEXT")
    private String transportationSuggestions;

    @Column(name = "recommendation_reason", columnDefinition = "TEXT")
    private String recommendationReason;

    @Column(name = "ai_confidence_score")
    private Double aiConfidenceScore;

    @Column(name = "is_selected")
    @Builder.Default
    private Boolean isSelected = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
