package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.InningsSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface InningsSummaryRepository extends JpaRepository<InningsSummary, Long> {
    List<InningsSummary> findByMatchIdOrderByInningsNumberAsc(String matchId);
    Optional<InningsSummary> findByMatchIdAndInningsNumber(String matchId, int inningsNumber);

    @Modifying
    @Query("DELETE FROM InningsSummary s WHERE s.match.id = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
