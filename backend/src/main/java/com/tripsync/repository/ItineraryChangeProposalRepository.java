package com.tripsync.repository;

import com.tripsync.entity.ItineraryChangeProposal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItineraryChangeProposalRepository extends JpaRepository<ItineraryChangeProposal, Long> {
    List<ItineraryChangeProposal> findByTripIdOrderByCreatedAtDesc(Long tripId);
    List<ItineraryChangeProposal> findByTripIdAndStatusOrderByCreatedAtDesc(
            Long tripId, ItineraryChangeProposal.ProposalStatus status);
}
