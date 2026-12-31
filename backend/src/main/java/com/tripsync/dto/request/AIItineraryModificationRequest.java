package com.tripsync.dto.request;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import com.tripsync.dto.response.AIItineraryResponse;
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
public class AIItineraryModificationRequest {

    private String tripId;
    private String destination;
    private String country;
    private Integer durationDays;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer numTravelers;
    private String currency;
    private List<AIItineraryResponse.DayPlan> currentItinerary;
    private List<String> lockedActivityIds;
    private String modificationType;
    private String modificationDetails;
    private BigDecimal budgetMin;
    private BigDecimal budgetMax;
    private List<String> preferences;
}
