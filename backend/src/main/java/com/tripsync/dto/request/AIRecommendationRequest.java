package com.tripsync.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO sent TO the Python FastAPI AI service for destination recommendations.
 * Contains aggregated group preference data.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIRecommendationRequest {

    private Long tripId;
    private List<MemberPreference> memberPreferences;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MemberPreference {
        private Long userId;
        private String userName;
        private BigDecimal minBudget;
        private BigDecimal maxBudget;
        private List<String> destinations;
        private List<String> interests;
        private String foodPreferences;
        private String accommodationPreferences;
        private String transportationPreferences;
        private List<DateRange> dateRanges;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DateRange {
        private String startDate;
        private String endDate;
    }
}
