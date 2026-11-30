package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Trip Member Response DTO.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripMemberResponse {

    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private String role;
    private LocalDateTime joinedAt;
}
