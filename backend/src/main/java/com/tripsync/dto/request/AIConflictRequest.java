package com.tripsync.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO sent TO the Python FastAPI AI service for conflict analysis.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIConflictRequest {

    private Long tripId;
    private List<MemberPreferenceSummary> memberPreferences;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MemberPreferenceSummary {
        private Long userId;
        private String userName;
        private BigDecimal minBudget;
        private BigDecimal maxBudget;
        private List<String> destinations;
        private List<String> interests;
        private String foodPreferences;
        private String accommodationPreferences;
        private String transportationPreferences;
        private List<String> availableDateRanges;
    }
}
