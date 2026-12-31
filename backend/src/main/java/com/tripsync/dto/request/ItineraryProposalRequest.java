package com.tripsync.dto.request;

import com.tripsync.entity.ItineraryActivity;
import com.tripsync.entity.ItineraryProposalChange;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
public class ItineraryProposalRequest {
    @NotEmpty
    @Size(max = 30)
    @Valid
    private List<ChangeRequest> changes;

    @Data
    public static class ChangeRequest {
        @NotNull
        private ItineraryProposalChange.ChangeType changeType;
        private Long activityId;
        private Integer dayNumber;
        private LocalDate activityDate;
        private ItineraryActivity.TimeSlot timeSlot;
        private String title;
        private String description;
        private String location;
        @Positive
        private BigDecimal estimatedCost;
        private LocalTime startTime;
        private LocalTime endTime;
        private String foodSuggestion;
        private String transportSuggestion;
        private String notes;
    }
}
