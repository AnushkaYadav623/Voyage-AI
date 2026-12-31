package com.tripsync.service;

import com.tripsync.dto.request.CreateExpenseRequest;
import com.tripsync.dto.response.ExpenseOverviewResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.ExpenseRepository;
import com.tripsync.repository.TripMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final TripMemberRepository tripMemberRepository;
    private final TripService tripService;
    private final UserService userService;

    public ExpenseService(ExpenseRepository expenseRepository,
                          TripMemberRepository tripMemberRepository,
                          TripService tripService,
                          UserService userService) {
        this.expenseRepository = expenseRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.tripService = tripService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public ExpenseOverviewResponse getOverview(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        return buildOverview(tripId);
    }

    @Transactional
    public ExpenseOverviewResponse createExpense(Long tripId, CreateExpenseRequest request) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);
        List<TripMember> members = tripMemberRepository.findByTripId(tripId);
        Map<Long, TripMember> membersByUserId = members.stream()
                .collect(Collectors.toMap(member -> member.getUser().getId(), member -> member));
        List<Long> participantIds = request.getParticipantUserIds().stream().distinct().toList();
        if (participantIds.size() != request.getParticipantUserIds().size()) {
            throw new BadRequestException("Expense participants must not contain duplicates");
        }
        if (participantIds.stream().anyMatch(id -> !membersByUserId.containsKey(id))) {
            throw new BadRequestException("Every expense participant must be a current trip member");
        }
        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) throw new BadRequestException("Expense amount must be positive");

        Expense expense = Expense.builder()
                .trip(trip)
                .paidBy(userService.getCurrentUser())
                .description(request.getDescription().trim())
                .amount(amount)
                .category(request.getCategory())
                .expenseDate(request.getExpenseDate())
                .splitType(Expense.SplitType.EQUAL)
                .build();

        BigDecimal baseShare = amount.divide(
                BigDecimal.valueOf(participantIds.size()), 2, RoundingMode.DOWN);
        BigDecimal distributed = BigDecimal.ZERO;
        for (int index = 0; index < participantIds.size(); index++) {
            BigDecimal share = index == participantIds.size() - 1
                    ? amount.subtract(distributed) : baseShare;
            distributed = distributed.add(share);
            expense.getSplits().add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(membersByUserId.get(participantIds.get(index)).getUser())
                    .shareAmount(share)
                    .isSettled(false)
                    .build());
        }
        expenseRepository.save(expense);
        return buildOverview(tripId);
    }

    @Transactional
    public ExpenseOverviewResponse deleteExpense(Long tripId, Long expenseId) {
        tripService.validateMembership(tripId);
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", expenseId));
        if (!Objects.equals(expense.getTrip().getId(), tripId)) {
            throw new ResourceNotFoundException("Expense", "id", expenseId);
        }
        if (!Objects.equals(expense.getPaidBy().getId(), userService.getCurrentUserId())) {
            tripService.validateAdmin(tripId);
        }
        expenseRepository.delete(expense);
        return buildOverview(tripId);
    }

    private ExpenseOverviewResponse buildOverview(Long tripId) {
        List<TripMember> members = tripMemberRepository.findByTripId(tripId);
        List<Expense> expenses = expenseRepository.findByTripId(tripId);
        Map<Long, BalanceAccumulator> balances = new LinkedHashMap<>();
        members.forEach(member -> balances.put(member.getUser().getId(),
                new BalanceAccumulator(member.getUser().getId(), member.getUser().getName())));

        List<ExpenseOverviewResponse.ExpenseItem> expenseItems = expenses.stream()
                .map(expense -> {
                    BalanceAccumulator payer = balances.get(expense.getPaidBy().getId());
                    if (payer != null) payer.totalPaid = payer.totalPaid.add(expense.getAmount());
                    List<ExpenseOverviewResponse.Split> splits = expense.getSplits().stream()
                            .map(split -> {
                                BalanceAccumulator owingMember = balances.get(split.getUser().getId());
                                if (owingMember != null) {
                                    owingMember.totalOwed = owingMember.totalOwed.add(split.getShareAmount());
                                }
                                return ExpenseOverviewResponse.Split.builder()
                                        .userId(split.getUser().getId())
                                        .userName(split.getUser().getName())
                                        .shareAmount(split.getShareAmount())
                                        .build();
                            })
                            .toList();
                    return ExpenseOverviewResponse.ExpenseItem.builder()
                            .id(expense.getId())
                            .description(expense.getDescription())
                            .amount(expense.getAmount())
                            .category(expense.getCategory())
                            .expenseDate(expense.getExpenseDate())
                            .paidByUserId(expense.getPaidBy().getId())
                            .paidByName(expense.getPaidBy().getName())
                            .splits(splits)
                            .createdAt(expense.getCreatedAt())
                            .build();
                })
                .toList();

        List<ExpenseOverviewResponse.MemberBalance> memberBalances = balances.values().stream()
                .map(BalanceAccumulator::toResponse)
                .toList();
        List<ExpenseOverviewResponse.Settlement> settlements = settle(balances);
        BigDecimal total = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ExpenseOverviewResponse.builder()
                .tripId(tripId)
                .totalExpenses(total)
                .expenses(expenseItems)
                .memberBalances(memberBalances)
                .settlements(settlements)
                .build();
    }

    private List<ExpenseOverviewResponse.Settlement> settle(
            Map<Long, BalanceAccumulator> balances) {
        List<BalanceAccumulator> debtors = balances.values().stream()
                .filter(balance -> balance.netBalance().signum() < 0)
                .sorted(Comparator.comparing(BalanceAccumulator::netBalance))
                .collect(Collectors.toCollection(ArrayList::new));
        List<BalanceAccumulator> creditors = balances.values().stream()
                .filter(balance -> balance.netBalance().signum() > 0)
                .sorted(Comparator.comparing(BalanceAccumulator::netBalance).reversed())
                .collect(Collectors.toCollection(ArrayList::new));
        List<ExpenseOverviewResponse.Settlement> settlements = new ArrayList<>();
        int debtorIndex = 0;
        int creditorIndex = 0;
        while (debtorIndex < debtors.size() && creditorIndex < creditors.size()) {
            BalanceAccumulator debtor = debtors.get(debtorIndex);
            BalanceAccumulator creditor = creditors.get(creditorIndex);
            BigDecimal amount = debtor.netBalance().abs().min(creditor.netBalance())
                    .setScale(2, RoundingMode.HALF_UP);
            if (amount.signum() > 0) {
                settlements.add(ExpenseOverviewResponse.Settlement.builder()
                        .fromUserId(debtor.userId)
                        .fromMember(debtor.userName)
                        .toUserId(creditor.userId)
                        .toMember(creditor.userName)
                        .amount(amount)
                        .build());
            }
            debtor.settledAmount = debtor.settledAmount.add(amount);
            creditor.settledAmount = creditor.settledAmount.subtract(amount);
            if (debtor.netBalance().signum() == 0) debtorIndex++;
            if (creditor.netBalance().signum() == 0) creditorIndex++;
        }
        return settlements;
    }

    private static class BalanceAccumulator {
        private final Long userId;
        private final String userName;
        private BigDecimal totalPaid = BigDecimal.ZERO;
        private BigDecimal totalOwed = BigDecimal.ZERO;
        private BigDecimal settledAmount = BigDecimal.ZERO;

        private BalanceAccumulator(Long userId, String userName) {
            this.userId = userId;
            this.userName = userName;
        }

        private BigDecimal netBalance() {
            return totalPaid.subtract(totalOwed).add(settledAmount).setScale(2, RoundingMode.HALF_UP);
        }

        private ExpenseOverviewResponse.MemberBalance toResponse() {
            return ExpenseOverviewResponse.MemberBalance.builder()
                    .userId(userId)
                    .userName(userName)
                    .totalPaid(totalPaid)
                    .totalOwed(totalOwed)
                    .netBalance(totalPaid.subtract(totalOwed).setScale(2, RoundingMode.HALF_UP))
                    .build();
        }
    }
}
