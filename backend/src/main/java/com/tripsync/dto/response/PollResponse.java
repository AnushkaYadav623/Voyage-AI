package com.tripsync.dto.response;

import com.tripsync.entity.Poll;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PollResponse {
    private Long id;
    private Long tripId;
    private Long createdById;
    private String createdByName;
    private String question;
    private Poll.PollType pollType;
    private Poll.PollStatus status;
    private LocalDateTime deadline;
    private LocalDateTime createdAt;
    private Long selectedOptionId;
    private List<OptionResponse> options;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OptionResponse {
        private Long id;
        private String optionText;
        private Integer voteCount;
        private List<VoterResponse> voters;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class VoterResponse {
        private Long userId;
        private String name;
    }
}
