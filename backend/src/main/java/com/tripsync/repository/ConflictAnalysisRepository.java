package com.tripsync.repository;

import com.tripsync.entity.ConflictAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConflictAnalysisRepository extends JpaRepository<ConflictAnalysis, Long> {
}
