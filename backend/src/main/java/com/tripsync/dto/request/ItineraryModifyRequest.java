package com.tripsync.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO for requesting itinerary modification.
 * The AI will regenerate the itinerary based on these changes.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItineraryModifyRequest {

    private String modificationType;
    private BigDecimal newBudgetPerPerson;
    private String newStartDate;
    private String newEndDate;
    private Integer newTotalDays;
    private String newDestination;
    private List<String> addActivities;
    private List<String> removeActivities;
    private List<String> lockedActivityIds;
    private String additionalNotes;
}
