package com.krikbuzz.live;

import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.CommentaryRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.simulator.CricketSimulatorEngine;
import com.krikbuzz.live.simulator.CricketSimulatorEngine.BallOutcome;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiCapabilitiesTest {

    @Autowired
    private CricketSimulatorEngine simulatorEngine;

    @Autowired
    private CommentaryRepository commentaryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void commentaryAskMatchAndInningsSummaryAreGroundedInDatabase() throws Exception {
        simulatorEngine.resetMatchForLoop("demo");

        // Simulate 6 deliveries (Over 1: 6 + 4 + 1 + 0 + 0 + 1 = 12 runs, 0 wickets)
        BallDto b1 = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(6, 0, Ball.ExtraType.NONE, false, null, "6"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(4, 0, Ball.ExtraType.NONE, false, null, "4"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 0, Ball.ExtraType.NONE, false, null, "0"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 0, Ball.ExtraType.NONE, false, null, "0"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));

        // Wait briefly for @Async commentary persistence
        for (int i = 0; i < 20; i++) {
            if (commentaryRepository.findByBallId(b1.id()).isPresent()) break;
            Thread.sleep(100);
        }
        assertThat(commentaryRepository.findByBallId(b1.id())).isPresent();

        User fan = userRepository.findByEmailIgnoreCase("fan@krikbuzz.live").orElseThrow();
        String fanToken = jwtService.generateToken(fan);

        // Ask team score -> must report exact 12/0
        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the current team score?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer", containsString("12/0")));

        // Ask last over runs -> must report 12 run(s)
        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"How many runs were scored in the last over?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer", containsString("12")));

        // Ask top scorer -> Rohit Sharma scored 11 runs (6+4+1)
        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Who is the top scorer?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer", containsString("Rohit Sharma")))
                .andExpect(jsonPath("$.answer", containsString("11")));

        // Out-of-scope question -> unavailable guardrail
        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the weather forecast and ticket price?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer", containsString("unavailable")));

        // Innings summary for completed match returns verified stats and 3 highlights
        mockMvc.perform(get("/api/matches/ind-eng-t20-series/summaries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summaries.length()").value(2))
                .andExpect(jsonPath("$.summaries[0].highlights.length()").value(3))
                .andExpect(jsonPath("$.summaries[0].verifiedStats.score").value("194/5"));
    }
}
