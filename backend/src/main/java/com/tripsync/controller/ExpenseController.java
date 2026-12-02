package com.tripsync.controller;

import com.tripsync.dto.request.CreateExpenseRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.ExpenseResponse;
import com.tripsync.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/expenses")
public class ExpenseController {
    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ExpenseResponse>>> getExpenses(@PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.success("Expenses retrieved", expenseService.getExpenses(tripId)));
    }

    @GetMapping("/{expenseId}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> getExpense(
            @PathVariable Long tripId, @PathVariable Long expenseId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Expense retrieved", expenseService.getExpense(tripId, expenseId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @PathVariable Long tripId, @Valid @RequestBody CreateExpenseRequest request) {
        ExpenseResponse expense = expenseService.createExpense(tripId, request);
        return new ResponseEntity<>(ApiResponse.success("Expense recorded", expense), HttpStatus.CREATED);
    }

    @PatchMapping("/{expenseId}/settle")
    public ResponseEntity<ApiResponse<ExpenseResponse>> settleMyShare(
            @PathVariable Long tripId, @PathVariable Long expenseId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Your expense share is settled", expenseService.settleMyShare(tripId, expenseId)));
    }
}
