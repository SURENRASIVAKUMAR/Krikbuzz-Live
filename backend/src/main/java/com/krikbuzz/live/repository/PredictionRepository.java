package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    Optional<Prediction> findByMatchIdAndUserIdAndInningsNumberAndOverNumber(
            String matchId, Long userId, int inningsNumber, int overNumber);

    List<Prediction> findByMatchIdAndInningsNumberAndOverNumberAndStatus(
            String matchId, int inningsNumber, int overNumber, Prediction.PredictionStatus status);

    List<Prediction> findByMatchIdAndUserIdOrderByCreatedAtDesc(String matchId, Long userId);

    List<Prediction> findByUserIdOrderByCreatedAtDesc(Long userId);
}
