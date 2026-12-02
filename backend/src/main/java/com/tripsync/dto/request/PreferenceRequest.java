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
 *   "minBudget": 10000,
 *   "maxBudget": 50000,
 *   "dateRanges": [
 *     {"startDate": "2027-01-15", "endDate": "2027-01-20"}
 *   ],
 *   "destinations": ["Goa", "Manali", "Jaipur"],
 *   "interests": ["Beach", "Adventure", "History"],
 *   "foodPreferences": "Vegetarian",
 *   "accommodationPreferences": "Hotel",
 *   "transportationPreferences": "Flight"
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PreferenceRequest {

    @Positive(message = "Minimum budget must be positive")
    private BigDecimal minBudget;

    @Positive(message = "Maximum budget must be positive")
    private BigDecimal maxBudget;

    private String travelPace;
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
