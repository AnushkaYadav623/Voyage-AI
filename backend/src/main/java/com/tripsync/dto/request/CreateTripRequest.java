package com.tripsync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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

    @NotBlank(message = "Destination is required")
    @Size(max = 200, message = "Destination must not exceed 200 characters")
    private String destination;

    @NotNull(message = "Budget is required")
    @DecimalMin(value = "0.01", message = "Budget must be greater than zero")
    private BigDecimal budget;

    @NotNull(message = "Group size is required")
    @Min(value = 1, message = "Group size must be at least one")
    private Integer groupSize;

    @NotNull(message = "Interests must be provided")
    private List<@NotBlank @Size(max = 100) String> interests;

    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
}
