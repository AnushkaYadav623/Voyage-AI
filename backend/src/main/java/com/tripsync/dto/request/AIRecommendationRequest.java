package com.tripsync.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIRecommendationRequest {
    @JsonProperty("trip_id")
    private String tripId;
    @JsonProperty("group_size")
    private Integer groupSize;
    private String currency;
    @JsonProperty("departure_location")
    private String departureLocation;
    @JsonProperty("start_date")
    private LocalDate startDate;
    @JsonProperty("end_date")
    private LocalDate endDate;
    @JsonProperty("duration_days")
    private Integer durationDays;
    @JsonProperty("min_budget")
    private BigDecimal minBudget;
    @JsonProperty("max_budget")
    private BigDecimal maxBudget;
    private List<String> interests;
    @JsonProperty("preferred_environments")
    private List<String> preferredEnvironments;
    @JsonProperty("member_preferences")
    private List<AIRecommendationMemberPreference> memberPreferences;
    private List<String> activities;
    @JsonProperty("accommodation_preference")
    private String accommodationPreference;
    @JsonProperty("transport_preference")
    private String transportPreference;
    private List<String> constraints;
}
