package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * ItineraryActivity Entity — represents a single activity within an itinerary day.
 *
 * Each activity belongs to a specific day and time slot (MORNING, AFTERNOON, EVENING).
 */
@Entity
@Table(name = "itinerary_activities")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItineraryActivity {

    public enum TimeSlot {
        MORNING, AFTERNOON, EVENING
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "itinerary_id", nullable = false)
    private Itinerary itinerary;

    @Column(name = "day_number", nullable = false)
    private Integer dayNumber;

    @Column(name = "activity_date")
    private LocalDate activityDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "time_slot", nullable = false, length = 20)
    private TimeSlot timeSlot;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 300)
    private String location;

    @Column(name = "estimated_cost", precision = 10, scale = 2)
    private BigDecimal estimatedCost;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "food_suggestion", length = 500)
    private String foodSuggestion;

    @Column(name = "transport_suggestion", length = 500)
    private String transportSuggestion;

    @Column(length = 500)
    private String notes;
}
