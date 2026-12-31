package com.tripsync.dto.request;

import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Preference Request DTO.
 *
 * EXAMPLE:
 * {
 *   "budgetMin": 10000,
 *   "budgetMax": 50000,
 *   "availableStartDate": "2027-01-15",
 *   "availableEndDate": "2027-01-20",
 *   "preferredDestinations": ["Goa", "Manali"],
 *   "activities": ["Beach", "Trekking"],
 *   "foodPreferences": "Vegetarian",
 *   "shoppingPreferences": "Local markets",
 *   "needsAloneTime": false
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PreferenceRequest {

    @Positive(message = "Minimum budget must be positive")
    private BigDecimal budgetMin;

    @Positive(message = "Maximum budget must be positive")
    private BigDecimal budgetMax;

    private LocalDate availableStartDate;
    private LocalDate availableEndDate;
    private List<String> preferredDestinations;
    private List<String> activities;
    private String shoppingPreferences;
    private boolean needsAloneTime;

    // Legacy request fields remain accepted while clients migrate to the explicit preference names.
    @Positive(message = "Minimum budget must be positive")
    private BigDecimal minBudget;

    @Positive(message = "Maximum budget must be positive")
    private BigDecimal maxBudget;
    private List<DateRangeDto> dateRanges;
    private List<String> destinations;
    private List<String> interests;
    private String foodPreferences;
    private String accommodationPreferences;
    private String transportationPreferences;

    /**
     * Nested DTO for date ranges within preferences.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DateRangeDto {
        private LocalDate startDate;
        private LocalDate endDate;
    }
}
