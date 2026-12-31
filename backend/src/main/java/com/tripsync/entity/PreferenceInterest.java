package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * PreferenceInterest Entity — maps to 'preference_interests' table.
 * A member can have multiple travel interests (Beach, Adventure, History, etc.).
 */
@Entity
@Table(name = "preference_interests")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreferenceInterest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preference_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private TripPreference preference;

    @Column(nullable = false, length = 100)
    private String interest;
}
