package com.tripsync.dto.request;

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
public class AIRecommendationMemberPreference {
    @JsonProperty("member_name")
    private String memberName;
    @JsonProperty("preferred_destinations")
    private List<String> preferredDestinations;
    @JsonProperty("travel_style")
    private String travelStyle;
    private List<String> interests;
    @JsonProperty("min_budget")
    private BigDecimal minBudget;
    @JsonProperty("max_budget")
    private BigDecimal maxBudget;
    @JsonProperty("date_constraints")
    private List<String> dateConstraints;
    @JsonProperty("food_preferences")
    private String foodPreferences;
    @JsonProperty("accommodation_preference")
    private String accommodationPreference;
    @JsonProperty("transport_preference")
    private String transportPreference;
}
