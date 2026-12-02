package com.tripsync.dto.response;

import com.tripsync.entity.Expense;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseResponse {
    private Long id;
    private Long tripId;
    private Long paidById;
    private String paidByName;
    private String description;
    private BigDecimal amount;
    private String category;
    private LocalDate expenseDate;
    private Expense.SplitType splitType;
    private LocalDateTime createdAt;
    private List<SplitResponse> splits;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SplitResponse {
        private Long id;
        private Long userId;
        private String userName;
        private BigDecimal shareAmount;
        private Boolean isSettled;
    }
}
