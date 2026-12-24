package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Commentary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CommentaryRepository extends JpaRepository<Commentary, Long> {
    Optional<Commentary> findByBallId(Long ballId);
    List<Commentary> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, int since);
    List<Commentary> findByMatchIdOrderBySeqDesc(String matchId);

    @Modifying
    @Query("DELETE FROM Commentary c WHERE c.match.id = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
