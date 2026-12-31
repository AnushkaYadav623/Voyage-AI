package com.tripsync.dto.response;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AIRecommendationResponse {

    private String requestId;
    private String tripId;
    private List<RecommendedDestination> recommendations;
    private Integer groupSize;
    private String currency;
    private String disclaimer;
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class RecommendedDestination {
        private String name;
        private String country;
        private String description;
        private Double suitabilityScore;
        private String suitabilityLabel;
        private Double estimatedTotalCost;
        private Double estimatedPerPersonCost;
        private String budgetCompatibility;
        private List<String> preferenceMatchDetails;
        private List<String> mainAttractions;
        private List<String> advantages;
        private List<String> disadvantages;
        private List<String> reasons;
        private List<String> assumptions;
    }
}
