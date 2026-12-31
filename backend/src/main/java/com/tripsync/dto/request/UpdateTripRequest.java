package com.tripsync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Update Trip Request DTO. All fields optional — only provided fields update.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTripRequest {

    @Size(max = 200, message = "Trip name must not exceed 200 characters")
    private String name;

    @Size(max = 200, message = "Destination must not exceed 200 characters")
    private String destination;

    @DecimalMin(value = "0.01", message = "Budget must be greater than zero")
    private BigDecimal budget;

    @Min(value = 1, message = "Group size must be at least one")
    private Integer groupSize;

    private List<@NotBlank @Size(max = 100) String> interests;

    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status; // "PLANNING", "ACTIVE", "COMPLETED", "CANCELLED"
}
