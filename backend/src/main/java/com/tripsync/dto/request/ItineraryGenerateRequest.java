package com.tripsync.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItineraryGenerateRequest {
    @Size(max = 200, message = "Destination must not exceed 200 characters")
    private String destination;
}
