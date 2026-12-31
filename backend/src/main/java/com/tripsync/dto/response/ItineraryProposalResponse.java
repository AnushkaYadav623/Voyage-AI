package com.tripsync.dto.response;

import com.tripsync.entity.ItineraryActivity;
import com.tripsync.entity.ItineraryChangeProposal;
import com.tripsync.entity.ItineraryProposalChange;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
public class ItineraryProposalResponse {
    private Long id;
    private Long itineraryId;
    private Integer itineraryVersion;
    private Long proposedByUserId;
    private String proposedByName;
    private ItineraryChangeProposal.ProposalStatus status;
    private List<Long> approvedMemberIds;
    private int approvalCount;
    private int requiredApprovals;
    private List<Change> changes;
    private LocalDateTime createdAt;

    @Data
    @Builder
    public static class Change {
        private ItineraryProposalChange.ChangeType changeType;
        private Long activityId;
        private Integer dayNumber;
        private LocalDate activityDate;
        private ItineraryActivity.TimeSlot timeSlot;
        private String title;
        private String description;
        private String location;
        private BigDecimal estimatedCost;
        private LocalTime startTime;
        private LocalTime endTime;
        private String foodSuggestion;
        private String transportSuggestion;
        private String notes;
    }
}
