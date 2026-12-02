package com.tripsync.dto.request;

import com.tripsync.entity.Expense;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateExpenseRequest {
    @NotBlank
    @Size(max = 300)
    private String description;

    @NotNull
    @DecimalMin(value = "0.01")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal amount;

    @Size(max = 100)
    private String category;

    private LocalDate expenseDate;

    @NotNull
    private Expense.SplitType splitType = Expense.SplitType.EQUAL;

    @Valid
    private List<SplitRequest> splits;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SplitRequest {
        @NotNull
        private Long userId;

        @NotNull
        @DecimalMin(value = "0.00")
        @Digits(integer = 10, fraction = 2)
        private BigDecimal shareAmount;
    }
}
