package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface BallRepository extends JpaRepository<Ball, Long> {
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, int since);
    List<Ball> findByMatchIdOrderBySeqAsc(String matchId);
    List<Ball> findTop24ByMatchIdOrderBySeqDesc(String matchId);
    Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);
    List<Ball> findByMatchIdAndInningsNumberAndOverNumberOrderBySeqAsc(String matchId, int inningsNumber, int overNumber);
    List<Ball> findByMatchIdAndInningsNumberOrderBySeqAsc(String matchId, int inningsNumber);

    @Query("SELECT COALESCE(MAX(b.seq), 0) FROM Ball b WHERE b.match.id = :matchId")
    int findMaxSeqByMatchId(@Param("matchId") String matchId);

    @Modifying
    @Query("DELETE FROM Ball b WHERE b.match.id = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
