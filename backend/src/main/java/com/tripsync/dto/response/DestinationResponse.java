package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for Destination data shown to the frontend.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DestinationResponse {

    private Long id;
    private Long tripId;
    private String name;
    private String country;
    private String description;
    private BigDecimal estimatedCostPerPerson;
    private String budgetCompatibility;
    private String interestCompatibility;
    private String accommodationSuggestions;
    private String attractionSuggestions;
    private String foodSuggestions;
    private String transportationSuggestions;
    private String recommendationReason;
    private Double aiConfidenceScore;
    private Boolean isSelected;
    private LocalDateTime createdAt;
}
