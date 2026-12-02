package com.tripsync.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIRecommendationResponse {
    @JsonProperty("request_id")
    private String requestId;
    @JsonProperty("trip_id")
    private String tripId;
    private List<DestinationRecommendation> recommendations;
    @JsonProperty("group_size")
    private Integer groupSize;
    private String currency;
    private String disclaimer;
    @JsonProperty("generated_at")
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DestinationRecommendation {
        private String name;
        private String country;
        private String description;
        @JsonProperty("suitability_score")
        private Double suitabilityScore;
        @JsonProperty("suitability_label")
        private String suitabilityLabel;
        @JsonProperty("estimated_total_cost")
        private BigDecimal estimatedTotalCost;
        @JsonProperty("estimated_per_person_cost")
        private BigDecimal estimatedPerPersonCost;
        @JsonProperty("budget_compatibility")
        private String budgetCompatibility;
        @JsonProperty("preference_match_details")
        private List<String> preferenceMatchDetails;
        @JsonProperty("main_attractions")
        private List<String> mainAttractions;
        private List<String> advantages;
        private List<String> disadvantages;
        private List<String> reasons;
        private List<String> assumptions;
    }
}
