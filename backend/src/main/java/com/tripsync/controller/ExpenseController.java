package com.tripsync.controller;

import com.tripsync.dto.request.CreateExpenseRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.ExpenseOverviewResponse;
import com.tripsync.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips/{tripId}/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ExpenseOverviewResponse>> getExpenses(
            @PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Expenses and settlement plan retrieved", expenseService.getOverview(tripId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseOverviewResponse>> createExpense(
            @PathVariable Long tripId, @Valid @RequestBody CreateExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Expense added successfully", expenseService.createExpense(tripId, request)));
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<ApiResponse<ExpenseOverviewResponse>> deleteExpense(
            @PathVariable Long tripId, @PathVariable Long expenseId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Expense deleted successfully", expenseService.deleteExpense(tripId, expenseId)));
    }
}
