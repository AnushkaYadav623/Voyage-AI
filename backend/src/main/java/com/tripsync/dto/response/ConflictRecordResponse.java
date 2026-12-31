package com.tripsync.dto.response;

import com.tripsync.entity.Conflict;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ConflictRecordResponse {
    private Long id;
    private Long tripId;
    private Conflict.ConflictType type;
    private String description;
    private Conflict.ConflictStatus status;
    private boolean aiDetected;
    private String suggestedSolution;
    private String createdByName;
    private LocalDateTime createdAt;
}
