package com.tripsync.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Join Trip Request DTO.
 * { "invitationCode": "A1B2C3D4" }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class JoinTripRequest {

    @NotBlank(message = "Invitation code is required")
    private String invitationCode;
}
