package com.krikbuzz.live;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.*;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdvancedFeaturesTest {

    @Autowired
    private CricketSimulatorEngine simulatorEngine;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PredictionRepository predictionRepository;

    @Autowired
    private PredictionScoreRepository predictionScoreRepository;

    @Autowired
    private FanPollRepository fanPollRepository;

    @Autowired
    private FanPollVoteRepository fanPollVoteRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void f1WinProbabilityAndF4PartnershipAndOutcomeBreakdownWorkWithRealBalls() throws Exception {
        simulatorEngine.resetMatchForLoop("demo");

        // Simulate 4 balls including a boundary and a wicket reset
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(4, 0, Ball.ExtraType.NONE, false, null, "4"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(6, 0, Ball.ExtraType.NONE, false, null, "6"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 0, Ball.ExtraType.NONE, true, "Bowled", "W"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));

        mockMvc.perform(get("/api/matches/demo/analytics/win-probability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heuristicModel").value(true))
                .andExpect(jsonPath("$.teamAWinPct", greaterThan(0.0)))
                .andExpect(jsonPath("$.timeline", hasSize(greaterThanOrEqualTo(4))));

        mockMvc.perform(get("/api/matches/demo/analytics/batting-breakdown").param("innings", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shotCoordinatesAvailable").value(false))
                .andExpect(jsonPath("$.fours").value(1))
                .andExpect(jsonPath("$.sixes").value(1))
                .andExpect(jsonPath("$.partnerships", hasSize(2)))
                .andExpect(jsonPath("$.currentPartnership.runs").value(1))
                .andExpect(jsonPath("$.currentPartnership.balls").value(1));
    }

    @Test
    void f7StreakMultiplierAndLivePollsPreventDuplicatesAndPersist() throws Exception {
        fanPollVoteRepository.deleteAll();
        fanPollRepository.deleteAll();
        predictionRepository.deleteAll();
        predictionScoreRepository.deleteAll();
        simulatorEngine.resetMatchForLoop("demo");

        User fan = userRepository.findByEmailIgnoreCase("fan@krikbuzz.live").orElseThrow();
        fan.setCurrentPredictionStreak(0);
        fan.setBestPredictionStreak(0);
        fan.setStreakTier(null);
        userRepository.save(fan);
        String fanToken = jwtService.generateToken(fan);

        // Over 1: predict 0-5 (actual 0 runs -> exact #1 -> 10 pts)
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"0-5\"}"))
                .andExpect(status().isCreated());
        for (int i = 0; i < 6; i++) {
            simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 0, Ball.ExtraType.NONE, false, null, "0"));
        }

        // Over 2: predict 6-10 (actual 6 runs -> consecutive exact #2 -> Warm Streak 2x -> +20 pts -> total 30)
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":2,\"bucket\":\"6-10\"}"))
                .andExpect(status().isCreated());
        for (int i = 0; i < 6; i++) {
            simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));
        }

        mockMvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaderboard[0].totalPoints").value(30))
                .andExpect(jsonPath("$.leaderboard[0].currentStreak").value(2))
                .andExpect(jsonPath("$.leaderboard[0].streakTier").value("Warm Streak"))
                .andExpect(jsonPath("$.leaderboard[0].streakMultiplier").value(2));

        // Fetch open polls and cast vote; verify duplicate vote rejected with 409 Conflict
        String pollsJson = mockMvc.perform(get("/api/matches/demo/polls")
                        .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.polls", hasSize(greaterThanOrEqualTo(3))))
                .andReturn().getResponse().getContentAsString();

        var root = new com.fasterxml.jackson.databind.ObjectMapper().readTree(pollsJson);
        long pollId = root.get("polls").get(0).get("id").asLong();
        String option = root.get("polls").get(0).get("options").get(0).get("label").asText();

        mockMvc.perform(post("/api/matches/demo/polls/" + pollId + "/vote")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"option\":\"" + option + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVotes").value(1))
                .andExpect(jsonPath("$.myVote").value(option));

        mockMvc.perform(post("/api/matches/demo/polls/" + pollId + "/vote")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"option\":\"" + option + "\"}"))
                .andExpect(status().isConflict());
    }
}
