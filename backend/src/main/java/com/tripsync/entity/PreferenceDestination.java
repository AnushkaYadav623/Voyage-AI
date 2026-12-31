package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * PreferenceDestination Entity — maps to 'preference_destinations' table.
 * A member can prefer multiple destinations for a trip.
 */
@Entity
@Table(name = "preference_destinations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreferenceDestination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preference_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private TripPreference preference;

    @Column(name = "destination_name", nullable = false, length = 200)
    private String destinationName;
}
