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
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIItineraryRequest {
    @JsonProperty("trip_id")
    private String tripId;
    private String destination;
    private String country;
    @JsonProperty("start_date")
    private LocalDate startDate;
    @JsonProperty("end_date")
    private LocalDate endDate;
    @JsonProperty("duration_days")
    private Integer durationDays;
    @JsonProperty("num_travelers")
    private Integer numTravelers;
    private String currency;
    @JsonProperty("min_budget")
    private BigDecimal minBudget;
    @JsonProperty("max_budget")
    private BigDecimal maxBudget;
    private List<String> interests;
    private List<String> activities;
    @JsonProperty("food_preferences")
    private List<String> foodPreferences;
    @JsonProperty("dietary_restrictions")
    private List<String> dietaryRestrictions;
    @JsonProperty("accommodation_preference")
    private String accommodationPreference;
    @JsonProperty("transport_preference")
    private String transportPreference;
    private List<String> constraints;
}
