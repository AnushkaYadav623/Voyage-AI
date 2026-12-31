package com.tripsync.repository;

import com.tripsync.entity.ItineraryActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItineraryActivityRepository extends JpaRepository<ItineraryActivity, Long> {
    List<ItineraryActivity> findByItineraryIdOrderByDayNumberAscTimeSlotAsc(Long itineraryId);
    List<ItineraryActivity> findByItineraryIdAndDayNumber(Long itineraryId, Integer dayNumber);
}
