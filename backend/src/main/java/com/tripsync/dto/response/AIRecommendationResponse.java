package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO received FROM the Python FastAPI AI service with destination recommendations.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIRecommendationResponse {

    private List<RecommendedDestination> recommendations;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecommendedDestination {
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
    }
}
