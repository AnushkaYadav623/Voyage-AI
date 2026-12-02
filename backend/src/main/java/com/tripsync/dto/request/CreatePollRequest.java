package com.tripsync.dto.request;

import com.tripsync.entity.Poll;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreatePollRequest {
    @NotBlank
    @Size(max = 300)
    private String question;

    @NotNull
    private Poll.PollType pollType;

    @NotEmpty
    @Size(min = 2, max = 20)
    private List<@NotBlank @Size(max = 500) String> options;

    private LocalDateTime deadline;
}
