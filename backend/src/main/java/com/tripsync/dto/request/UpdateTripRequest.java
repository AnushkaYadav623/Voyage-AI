package com.tripsync.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Update Trip Request DTO. All fields optional — only provided fields update.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTripRequest {

    @Size(max = 200, message = "Trip name must not exceed 200 characters")
    private String name;

    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status; // "PLANNING", "ACTIVE", "COMPLETED", "CANCELLED"
}
