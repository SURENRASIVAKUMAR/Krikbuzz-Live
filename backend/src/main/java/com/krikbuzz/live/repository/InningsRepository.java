package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Innings;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InningsRepository extends JpaRepository<Innings, Long> {
    List<Innings> findByMatchIdOrderByInningsNumberAsc(String matchId);
    Optional<Innings> findByMatchIdAndInningsNumber(String matchId, int inningsNumber);
}
