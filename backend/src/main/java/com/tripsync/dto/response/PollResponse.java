package com.tripsync.dto.response;

import com.tripsync.entity.Poll;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class PollResponse {
    private Long id;
    private Long tripId;
    private Long conflictId;
    private String question;
    private Poll.PollType pollType;
    private Poll.PollStatus status;
    private LocalDateTime deadline;
    private LocalDateTime createdAt;
    private String createdByName;
    private Long myVoteOptionId;
    private List<Option> options;

    @Data
    @Builder
    public static class Option {
        private Long id;
        private String optionText;
        private int voteCount;
        private double votePercentage;
    }
}
