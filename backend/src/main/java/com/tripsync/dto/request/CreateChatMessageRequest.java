package com.tripsync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateChatMessageRequest {

    @NotBlank
    @Size(max = 2000)
    private String content;
}
