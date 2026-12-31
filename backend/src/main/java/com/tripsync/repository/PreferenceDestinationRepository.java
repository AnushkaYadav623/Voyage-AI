package com.tripsync.repository;

import com.tripsync.entity.PreferenceDestination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PreferenceDestinationRepository extends JpaRepository<PreferenceDestination, Long> {
}
