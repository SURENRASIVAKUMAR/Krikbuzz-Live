package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.PredictionScore;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PredictionScoreRepository extends JpaRepository<PredictionScore, Long> {
    Optional<PredictionScore> findByMatchIdAndUserId(String matchId, Long userId);
    List<PredictionScore> findByMatchIdOrderByTotalPointsDescCorrectPredictionsDescUpdatedAtAsc(String matchId);
}
