package com.tripsync.dto.request;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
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
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AIItineraryRequest {

    private String tripId;
    private String destination;
    private String country;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer durationDays;
    private Integer numTravelers;
    private String currency;
    private BigDecimal minBudget;
    private BigDecimal maxBudget;
    private List<String> interests;
    private List<String> activities;
    private List<String> foodPreferences;
    private List<String> shoppingPreferences;
    private boolean needsAloneTime;
    private List<String> dietaryRestrictions;
    private String accommodationPreference;
    private String transportPreference;
    private List<String> constraints;
}
