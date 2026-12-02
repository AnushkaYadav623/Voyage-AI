package com.tripsync.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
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
public class AIItineraryModificationRequest {
    @JsonProperty("trip_id")
    private String tripId;
    private String destination;
    private String country;
    @JsonProperty("duration_days")
    private Integer durationDays;
    @JsonProperty("start_date")
    private LocalDate startDate;
    @JsonProperty("end_date")
    private LocalDate endDate;
    @JsonProperty("num_travelers")
    private Integer numTravelers;
    private String currency;
    @JsonProperty("current_itinerary")
    private List<AIItineraryResponse.ItineraryDay> currentItinerary;
    @JsonProperty("locked_activity_ids")
    private List<String> lockedActivityIds;
    @JsonProperty("modification_type")
    private String modificationType;
    @JsonProperty("modification_details")
    private String modificationDetails;
    @JsonProperty("budget_min")
    private BigDecimal budgetMin;
    @JsonProperty("budget_max")
    private BigDecimal budgetMax;
    private List<String> preferences;
}
