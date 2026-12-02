package com.tripsync.repository;

import com.tripsync.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VoteRepository extends JpaRepository<Vote, Long> {
    Optional<Vote> findByPollIdAndUserId(Long pollId, Long userId);
    boolean existsByPollIdAndUserId(Long pollId, Long userId);
    List<Vote> findByPollId(Long pollId);

    @Query("SELECT vote FROM Vote vote JOIN FETCH vote.user WHERE vote.poll.id = :pollId")
    List<Vote> findByPollIdWithUsers(@Param("pollId") Long pollId);
}
