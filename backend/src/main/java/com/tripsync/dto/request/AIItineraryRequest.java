package com.tripsync.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO sent TO the Python FastAPI AI service for itinerary generation.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIItineraryRequest {

    private Long tripId;
    private String destination;
    private String startDate;
    private String endDate;
    private Integer totalDays;
    private BigDecimal budgetPerPerson;
    private List<String> interests;
    private String foodPreferences;
    private String accommodationPreference;
    private String transportationPreference;
}
