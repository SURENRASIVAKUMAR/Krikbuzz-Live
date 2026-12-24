package com.krikbuzz.live;

import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.dto.MatchDtos.MatchDetailDto;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.service.MatchService;
import com.krikbuzz.live.simulator.CricketSimulatorEngine;
import com.krikbuzz.live.simulator.CricketSimulatorEngine.BallOutcome;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SimulatorAndScoreboardTest {

    @Autowired
    private CricketSimulatorEngine simulatorEngine;

    @Autowired
    private MatchService matchService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void scoringRulesLegalIllegalDeliveriesAndSequenceOrderingWorkCorrectly() throws Exception {
        simulatorEngine.resetMatchForLoop("demo");

        // 1. Wide: +1 run, legalBalls stays 0
        BallDto b1 = simulatorEngine.simulateSpecificOutcome("demo",
                new BallOutcome(0, 1, Ball.ExtraType.WIDE, false, null, "1wd"));
        assertThat(b1.legalDelivery()).isFalse();
        assertThat(b1.scoreSnapshot()).isEqualTo("1/0");
        assertThat(b1.oversSnapshot()).isEqualTo("0.0");

        // 2. No-ball + 4 off bat: +5 runs, legalBalls stays 0
        BallDto b2 = simulatorEngine.simulateSpecificOutcome("demo",
                new BallOutcome(4, 1, Ball.ExtraType.NO_BALL, false, null, "5nb"));
        assertThat(b2.legalDelivery()).isFalse();
        assertThat(b2.seq()).isEqualTo(b1.seq() + 1);
        assertThat(b2.scoreSnapshot()).isEqualTo("6/0");
        assertThat(b2.oversSnapshot()).isEqualTo("0.0");

        // 3. Six legal deliveries finish Over 1 (1.0 overs)
        BallDto b3 = simulatorEngine.simulateSpecificOutcome("demo",
                new BallOutcome(6, 0, Ball.ExtraType.NONE, false, null, "6"));
        assertThat(b3.oversSnapshot()).isEqualTo("0.1");

        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 1, Ball.ExtraType.BYE, false, null, "1b"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 1, Ball.ExtraType.LEG_BYE, false, null, "1lb"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 0, Ball.ExtraType.NONE, true, "Bowled", "W"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(2, 0, Ball.ExtraType.NONE, false, null, "2"));
        BallDto b8 = simulatorEngine.simulateSpecificOutcome("demo",
                new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));

        assertThat(b8.oversSnapshot()).isEqualTo("1.0");
        assertThat(b8.scoreSnapshot()).isEqualTo("17/1");
        assertThat(b8.seq()).isEqualTo(b1.seq() + 7);

        // Verify GET /api/matches/demo/balls?since=b2.seq returns b3..b8 in ascending seq order
        List<BallDto> sinceBalls = matchService.getBallsSince("demo", b2.seq());
        assertThat(sinceBalls).hasSize(6);
        assertThat(sinceBalls.get(0).seq()).isEqualTo(b3.seq());
        assertThat(sinceBalls.get(5).seq()).isEqualTo(b8.seq());

        // Verify detailed scorecard math
        MatchDetailDto detail = matchService.getMatchDetail("demo");
        assertThat(detail.innings().get(0).totalRuns()).isEqualTo(17);
        assertThat(detail.innings().get(0).wickets()).isEqualTo(1);
        assertThat(detail.innings().get(0).legalBalls()).isEqualTo(6);
        assertThat(detail.innings().get(0).extras()).isEqualTo(4); // 1wd + 1nb + 1b + 1lb
        assertThat(detail.innings().get(0).runRate()).isEqualTo("17.00");

        // Verify Admin vs Fan access on POST /api/matches/demo/simulate
        User admin = userRepository.findByEmailIgnoreCase("admin@krikbuzz.live").orElseThrow();
        User fan = userRepository.findByEmailIgnoreCase("fan@krikbuzz.live").orElseThrow();

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + jwtService.generateToken(fan)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + jwtService.generateToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls[0].type").value("ball"))
                .andExpect(jsonPath("$.balls[0].seq").value(b8.seq() + 1));

        mockMvc.perform(get("/api/matches/demo/balls").param("since", String.valueOf(b8.seq())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(1))
                .andExpect(jsonPath("$.balls[0].seq").value(b8.seq() + 1));
    }
}
