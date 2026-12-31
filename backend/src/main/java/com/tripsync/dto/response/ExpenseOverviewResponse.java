package com.tripsync.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ExpenseOverviewResponse {
    private Long tripId;
    private BigDecimal totalExpenses;
    private List<ExpenseItem> expenses;
    private List<MemberBalance> memberBalances;
    private List<Settlement> settlements;

    @Data
    @Builder
    public static class ExpenseItem {
        private Long id;
        private String description;
        private BigDecimal amount;
        private String category;
        private LocalDate expenseDate;
        private Long paidByUserId;
        private String paidByName;
        private List<Split> splits;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class Split {
        private Long userId;
        private String userName;
        private BigDecimal shareAmount;
    }

    @Data
    @Builder
    public static class MemberBalance {
        private Long userId;
        private String userName;
        private BigDecimal totalPaid;
        private BigDecimal totalOwed;
        private BigDecimal netBalance;
    }

    @Data
    @Builder
    public static class Settlement {
        private Long fromUserId;
        private String fromMember;
        private Long toUserId;
        private String toMember;
        private BigDecimal amount;
    }
}
