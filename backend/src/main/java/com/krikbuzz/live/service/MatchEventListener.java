package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.entity.Innings;

public interface MatchEventListener {
    default void onBallCommitted(BallDto ballDto) {}
    default void onOverCompleted(String matchId, int inningsNumber, int overNumber, int overRuns) {}
    default void onInningsCompleted(String matchId, Innings innings) {}
    default void onMatchReset(String matchId) {}
}
