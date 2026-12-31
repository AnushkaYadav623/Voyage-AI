package com.tripsync.repository;

import com.tripsync.entity.TripPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TripPreferenceRepository extends JpaRepository<TripPreference, Long> {
    Optional<TripPreference> findByTripIdAndUserId(Long tripId, Long userId);
    List<TripPreference> findByTripId(Long tripId);
    boolean existsByTripIdAndUserId(Long tripId, Long userId);
}
