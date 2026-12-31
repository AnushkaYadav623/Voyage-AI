package com.tripsync.repository;

import com.tripsync.entity.Itinerary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItineraryRepository extends JpaRepository<Itinerary, Long> {
    List<Itinerary> findByTripIdOrderByVersionDesc(Long tripId);
    Optional<Itinerary> findByTripIdAndVersion(Long tripId, Integer version);
    Optional<Itinerary> findFirstByTripIdOrderByVersionDesc(Long tripId);
    Optional<Itinerary> findFirstByTripIdAndStatusOrderByVersionDesc(
            Long tripId, Itinerary.ItineraryStatus status);
    int countByTripId(Long tripId);
}
