package com.tripsync.repository;

import com.tripsync.entity.PreferenceDateRange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PreferenceDateRangeRepository extends JpaRepository<PreferenceDateRange, Long> {
}
