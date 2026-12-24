package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.WinProbabilitySnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface WinProbabilitySnapshotRepository extends JpaRepository<WinProbabilitySnapshot, Long> {
    List<WinProbabilitySnapshot> findByMatchIdOrderBySeqAsc(String matchId);
    Optional<WinProbabilitySnapshot> findByMatchIdAndSeq(String matchId, int seq);
    Optional<WinProbabilitySnapshot> findTopByMatchIdOrderBySeqDesc(String matchId);

    @Modifying
    @Query("DELETE FROM WinProbabilitySnapshot w WHERE w.matchId = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
