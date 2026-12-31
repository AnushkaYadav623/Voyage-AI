package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "itinerary_proposal_changes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItineraryProposalChange {

    public enum ChangeType {
        ADD, REMOVE, EDIT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proposal_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private ItineraryChangeProposal proposal;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, length = 10)
    private ChangeType changeType;

    @Column(name = "activity_id")
    private Long activityId;

    @Column(name = "day_number")
    private Integer dayNumber;

    @Column(name = "activity_date")
    private LocalDate activityDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "time_slot", length = 20)
    private ItineraryActivity.TimeSlot timeSlot;

    @Column(length = 300)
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
