package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.FanPoll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FanPollRepository extends JpaRepository<FanPoll, Long> {
    List<FanPoll> findByMatchIdAndStatusOrderByIdAsc(String matchId, FanPoll.PollStatus status);
    List<FanPoll> findByMatchIdOrderByIdAsc(String matchId);
    Optional<FanPoll> findByMatchIdAndPollKeyAndStatus(String matchId, String pollKey, FanPoll.PollStatus status);

    @Modifying
    @Query("DELETE FROM FanPoll p WHERE p.matchId = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
