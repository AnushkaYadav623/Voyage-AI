package com.tripsync.dto.request;

import com.tripsync.entity.Conflict;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateConflictRequest {
    @NotNull
    private Conflict.ConflictType type;

    @NotBlank
    @Size(max = 4000)
    private String description;
}
