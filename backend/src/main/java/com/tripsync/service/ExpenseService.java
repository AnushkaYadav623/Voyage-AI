package com.tripsync.service;

import com.tripsync.dto.request.CreateExpenseRequest;
import com.tripsync.dto.response.ExpenseResponse;
import com.tripsync.entity.Expense;
import com.tripsync.entity.ExpenseSplit;
import com.tripsync.entity.Notification;
import com.tripsync.entity.Trip;
import com.tripsync.entity.TripMember;
import com.tripsync.entity.User;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.ExpenseRepository;
import com.tripsync.repository.ExpenseSplitRepository;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExpenseService {
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final TripMemberRepository tripMemberRepository;
    private final UserRepository userRepository;
    private final TripService tripService;
    private final UserService userService;
    private final NotificationService notificationService;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            ExpenseSplitRepository expenseSplitRepository,
            TripMemberRepository tripMemberRepository,
            UserRepository userRepository,
            TripService tripService,
            UserService userService,
            NotificationService notificationService) {
        this.expenseRepository = expenseRepository;
        this.expenseSplitRepository = expenseSplitRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.userRepository = userRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenses(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        return expenseRepository.findByTripId(tripId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ExpenseResponse getExpense(Long tripId, Long expenseId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        return mapToResponse(findExpenseInTrip(tripId, expenseId));
    }

    @Transactional
    public ExpenseResponse createExpense(Long tripId, CreateExpenseRequest request) {
        Trip trip = tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        Long currentUserId = userService.getCurrentUserId();
        User payer = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));
        List<TripMember> tripMembers = tripMemberRepository.findByTripId(tripId);
        Map<Long, User> membersById = tripMembers.stream()
                .map(TripMember::getUser)
                .collect(Collectors.toMap(User::getId, Function.identity()));

        Expense.SplitType splitType = request.getSplitType() == null
                ? Expense.SplitType.EQUAL : request.getSplitType();
        Expense expense = Expense.builder()
                .trip(trip)
                .paidBy(payer)
                .description(request.getDescription().trim())
                .amount(request.getAmount().setScale(2, RoundingMode.UNNECESSARY))
                .category(request.getCategory())
                .expenseDate(request.getExpenseDate())
                .splitType(splitType)
                .build();

        List<ExpenseSplit> splits = splitType == Expense.SplitType.EQUAL
                ? createEqualSplits(expense, tripMembers, request.getAmount())
                : createCustomSplits(expense, request, membersById);
        expense.getSplits().addAll(splits);
        Expense saved = expenseRepository.save(expense);
        notificationService.notifyTripMembers(
                trip,
                currentUserId,
                Notification.NotificationType.EXPENSE_ADDED,
                payer.getName() + " added an expense: " + expense.getDescription(),
                "/trips/" + tripId + "/expenses/" + saved.getId());
        return mapToResponse(saved);
    }

    @Transactional
    public ExpenseResponse settleMyShare(Long tripId, Long expenseId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        Expense expense = findExpenseInTrip(tripId, expenseId);
        Long currentUserId = userService.getCurrentUserId();
        ExpenseSplit split = expenseSplitRepository.findByExpenseIdAndUserId(expenseId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense share", "userId", currentUserId));
        split.setIsSettled(true);
        expenseSplitRepository.save(split);
        return mapToResponse(expense);
    }

    private List<ExpenseSplit> createEqualSplits(
            Expense expense, List<TripMember> members, BigDecimal amount) {
        if (members.isEmpty()) {
            throw new BadRequestException("An expense needs at least one trip member to split with");
        }
        BigDecimal baseShare = amount.divide(BigDecimal.valueOf(members.size()), 2, RoundingMode.DOWN);
        BigDecimal remainder = amount.subtract(baseShare.multiply(BigDecimal.valueOf(members.size())));
        int extraCents = remainder.movePointRight(2).intValueExact();
        List<ExpenseSplit> splits = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            BigDecimal share = baseShare.add(i < extraCents ? new BigDecimal("0.01") : BigDecimal.ZERO);
            splits.add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(members.get(i).getUser())
                    .shareAmount(share)
                    .isSettled(false)
                    .build());
        }
        return splits;
    }

    private List<ExpenseSplit> createCustomSplits(
            Expense expense, CreateExpenseRequest request, Map<Long, User> membersById) {
        List<CreateExpenseRequest.SplitRequest> requestedSplits = request.getSplits();
        if (requestedSplits == null || requestedSplits.isEmpty()) {
            throw new BadRequestException("Custom expense splits must include at least one member share");
        }
        HashSet<Long> includedUsers = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        List<ExpenseSplit> splits = new ArrayList<>();
        for (CreateExpenseRequest.SplitRequest requested : requestedSplits) {
            if (!includedUsers.add(requested.getUserId())) {
                throw new BadRequestException("Custom expense splits cannot include a member more than once");
            }
            User member = membersById.get(requested.getUserId());
            if (member == null) {
                throw new BadRequestException("Every custom expense split must belong to a trip member");
            }
            BigDecimal share = requested.getShareAmount().setScale(2, RoundingMode.UNNECESSARY);
            total = total.add(share);
            splits.add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(member)
                    .shareAmount(share)
                    .isSettled(false)
                    .build());
        }
        if (total.compareTo(request.getAmount()) != 0) {
            throw new BadRequestException("Expense shares must add up to the expense amount");
        }
        return splits;
    }

    private Expense findExpenseInTrip(Long tripId, Long expenseId) {
        return expenseRepository.findById(expenseId)
                .filter(expense -> Objects.equals(expense.getTrip().getId(), tripId))
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", expenseId));
    }

    private ExpenseResponse mapToResponse(Expense expense) {
        return ExpenseResponse.builder()
                .id(expense.getId())
                .tripId(expense.getTrip().getId())
                .paidById(expense.getPaidBy().getId())
                .paidByName(expense.getPaidBy().getName())
                .description(expense.getDescription())
                .amount(expense.getAmount())
                .category(expense.getCategory())
                .expenseDate(expense.getExpenseDate())
                .splitType(expense.getSplitType())
                .createdAt(expense.getCreatedAt())
                .splits(expense.getSplits().stream()
                        .map(split -> ExpenseResponse.SplitResponse.builder()
                                .id(split.getId())
                                .userId(split.getUser().getId())
                                .userName(split.getUser().getName())
                                .shareAmount(split.getShareAmount())
                                .isSettled(split.getIsSettled())
                                .build())
                        .toList())
                .build();
    }
}
