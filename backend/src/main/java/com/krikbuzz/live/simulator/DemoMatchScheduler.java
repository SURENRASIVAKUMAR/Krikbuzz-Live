package com.krikbuzz.live.simulator;

import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.repository.MatchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

@Component
public class DemoMatchScheduler {

    private static final Logger log = LoggerFactory.getLogger(DemoMatchScheduler.class);

    private final boolean enabled;
    private final MatchRepository matchRepository;
    private final CricketSimulatorEngine simulatorEngine;
    private final AtomicInteger postMatchCooldownTicks = new AtomicInteger(0);

    public DemoMatchScheduler(
            @Value("${krikbuzz.simulator.enabled:true}") boolean enabled,
            MatchRepository matchRepository,
            CricketSimulatorEngine simulatorEngine) {
        this.enabled = enabled;
        this.matchRepository = matchRepository;
        this.simulatorEngine = simulatorEngine;
    }

    @Scheduled(fixedDelayString = "${krikbuzz.simulator.interval-ms:3000}", initialDelay = 3000)
    public void tickDemoMatch() {
        if (!enabled) {
            return;
        }
        try {
            Match demo = matchRepository.findById("demo").orElse(null);
            if (demo == null) {
                return;
            }
            if (demo.getStatus() == Match.MatchStatus.COMPLETED) {
                // Allow fans/evaluators ~9 seconds to see completed match & AI summary before looping
                if (postMatchCooldownTicks.incrementAndGet() >= 3) {
                    postMatchCooldownTicks.set(0);
                    simulatorEngine.resetMatchForLoop("demo");
                }
                return;
            }
            postMatchCooldownTicks.set(0);
            simulatorEngine.simulateSingleBall("demo");
        } catch (Exception ex) {
            log.warn("Demo simulator tick skipped: {}", ex.getMessage());
        }
    }
}
