package com.tripsync.repository;

import com.tripsync.entity.Poll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PollRepository extends JpaRepository<Poll, Long> {
    List<Poll> findByTripId(Long tripId);
    List<Poll> findByTripIdAndStatus(Long tripId, Poll.PollStatus status);
}
