package com.tripsync.repository;

import com.tripsync.entity.ExpenseSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, Long> {
    List<ExpenseSplit> findByExpenseId(Long expenseId);
    java.util.Optional<ExpenseSplit> findByExpenseIdAndUserId(Long expenseId, Long userId);
    List<ExpenseSplit> findByUserId(Long userId);
    List<ExpenseSplit> findByUserIdAndIsSettled(Long userId, Boolean isSettled);
}
