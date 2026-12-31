package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Trip Response DTO.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripResponse {

    private Long id;
    private String name;
    private String description;
    private String destination;
    private BigDecimal budget;
    private Integer groupSize;
    private List<String> interests;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private String invitationCode;
    private Long createdById;
    private String createdByName;
    private int memberCount;
    private LocalDateTime createdAt;
}
