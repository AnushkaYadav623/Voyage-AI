package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Preference Response DTO.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreferenceResponse {

    private Long id;
    private Long userId;
    private String userName;
    private BigDecimal budgetMin;
    private BigDecimal budgetMax;
    private LocalDate availableStartDate;
    private LocalDate availableEndDate;
    private List<String> preferredDestinations;
    private List<String> activities;
    private String shoppingPreferences;
    private boolean needsAloneTime;
    private BigDecimal minBudget;
    private BigDecimal maxBudget;
    private List<DateRangeDto> dateRanges;
    private List<String> destinations;
    private List<String> interests;
    private String foodPreferences;
    private String accommodationPreferences;
    private String transportationPreferences;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DateRangeDto {
        private LocalDate startDate;
        private LocalDate endDate;
    }
}
