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
 * Itinerary Entity — stores AI-generated trip itineraries.
 *
 * VERSIONING: When the user requests modifications, a new version is created
 * rather than overwriting the old one. This lets the group compare versions.
 */
@Entity
@Table(name = "itineraries")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Itinerary {

    public enum ItineraryStatus {
        DRAFT, ACTIVE, MODIFIED, ARCHIVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Column(nullable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ItineraryStatus status = ItineraryStatus.DRAFT;

    @Column(name = "total_estimated_cost", precision = 12, scale = 2)
    private BigDecimal totalEstimatedCost;

    @Column(name = "total_days")
    private Integer totalDays;

    @Column(name = "destination_name", length = 200)
    private String destinationName;

    @Column(name = "modification_notes", columnDefinition = "TEXT")
    private String modificationNotes;

    @Column(name = "generated_by", length = 50)
    @Builder.Default
    private String generatedBy = "AI";

    @OneToMany(mappedBy = "itinerary", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ItineraryActivity> activities = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
