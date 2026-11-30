package com.tripsync.repository;

import com.tripsync.entity.Destination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DestinationRepository extends JpaRepository<Destination, Long> {
    List<Destination> findByTripId(Long tripId);
    List<Destination> findByTripIdAndIsSelected(Long tripId, Boolean isSelected);
}
