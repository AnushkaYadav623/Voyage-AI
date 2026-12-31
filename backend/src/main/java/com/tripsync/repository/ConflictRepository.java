package com.tripsync.repository;

import com.tripsync.entity.Conflict;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConflictRepository extends JpaRepository<Conflict, Long> {
    List<Conflict> findByTripIdOrderByCreatedAtDesc(Long tripId);
    List<Conflict> findByTripIdAndAiDetectedTrueAndStatus(
            Long tripId, Conflict.ConflictStatus status);
}
