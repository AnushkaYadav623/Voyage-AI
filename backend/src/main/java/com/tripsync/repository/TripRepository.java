package com.tripsync.repository;

import com.tripsync.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TripRepository extends JpaRepository<Trip, Long> {
    Optional<Trip> findByInvitationCode(String invitationCode);
    boolean existsByInvitationCode(String invitationCode);
}
