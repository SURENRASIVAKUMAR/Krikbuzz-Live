package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.FanPollVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FanPollVoteRepository extends JpaRepository<FanPollVote, Long> {
    List<FanPollVote> findByPollId(Long pollId);
    Optional<FanPollVote> findByPollIdAndUserId(Long pollId, Long userId);

    @Modifying
    @Query("DELETE FROM FanPollVote v WHERE v.poll.matchId = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
