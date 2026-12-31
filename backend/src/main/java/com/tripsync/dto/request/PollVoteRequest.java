package com.tripsync.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PollVoteRequest {
    @NotNull
    private Long optionId;
}
