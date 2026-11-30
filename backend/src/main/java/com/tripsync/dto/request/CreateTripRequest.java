package com.tripsync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Create Trip Request DTO.
 *
 * EXAMPLE:
 * {
 *   "name": "Goa Beach Trip 2027",
 *   "description": "Annual friends trip to Goa",
 *   "startDate": "2027-01-15",
 *   "endDate": "2027-01-20"
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateTripRequest {

    @NotBlank(message = "Trip name is required")
    @Size(max = 200, message = "Trip name must not exceed 200 characters")
    private String name;

    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
}
