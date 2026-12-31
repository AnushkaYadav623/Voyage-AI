package com.tripsync.dto.request;

import com.tripsync.entity.Poll;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CreatePollRequest {
    @NotBlank
    @Size(max = 300)
    private String question;

    @NotNull
    private Poll.PollType pollType;

    private LocalDateTime deadline;
    private Long conflictId;

    @NotEmpty
    @Size(min = 2, max = 20)
    private List<@NotBlank @Size(max = 500) String> options;
}
