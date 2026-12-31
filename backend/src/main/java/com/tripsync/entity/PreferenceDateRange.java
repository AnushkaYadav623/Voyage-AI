package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * PreferenceDateRange Entity — maps to 'preference_date_ranges' table.
 * A member can have multiple available date ranges for a trip.
 */
@Entity
@Table(name = "preference_date_ranges")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreferenceDateRange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preference_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private TripPreference preference;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;
}
