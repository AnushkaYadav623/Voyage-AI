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
public class AIRecommendationRequest {

    private String tripId;
    private Integer groupSize;
    private String currency;
    private String departureLocation;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer durationDays;
    private BigDecimal minBudget;
    private BigDecimal maxBudget;
    private List<String> interests;
    private List<String> preferredEnvironments;
    private List<String> activities;
    private List<String> foodPreferences;
    private List<String> shoppingPreferences;
    private boolean needsAloneTime;
    private String accommodationPreference;
    private String transportPreference;
    private List<String> constraints;
}
