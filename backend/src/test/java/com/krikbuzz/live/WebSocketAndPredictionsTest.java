package com.krikbuzz.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.repository.PredictionScoreRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.simulator.CricketSimulatorEngine;
import com.krikbuzz.live.simulator.CricketSimulatorEngine.BallOutcome;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSocketAndPredictionsTest {

    @LocalServerPort
    private int port;

    @Autowired
    private CricketSimulatorEngine simulatorEngine;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PredictionRepository predictionRepository;

    @Autowired
    private PredictionScoreRepository predictionScoreRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void websocketReplayOnReconnectPreservesStrictSequenceOrderWithZeroDuplicates() throws Exception {
        simulatorEngine.resetMatchForLoop("demo");

        // Generate 3 balls (say seq S1, S2, S3)
        BallDto b1 = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));
        BallDto b2 = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(4, 0, Ball.ExtraType.NONE, false, null, "4"));
        BallDto b3 = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(2, 0, Ball.ExtraType.NONE, false, null, "2"));

        // Client had processed up to b1.seq, disconnected, missed b2 and b3, and reconnects with since=b1.seq
        List<Integer> receivedSeqs = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch replayLatch = new CountDownLatch(2);
        CountDownLatch liveLatch = new CountDownLatch(1);

        StandardWebSocketClient client = new StandardWebSocketClient();
        String url = "ws://localhost:" + port + "/ws?matchId=demo&since=" + b1.seq();

        WebSocketSession session = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession sess, TextMessage message) throws Exception {
                JsonNode node = objectMapper.readTree(message.getPayload());
                if ("ball".equals(node.path("type").asText())) {
                    receivedSeqs.add(node.get("seq").asInt());
                    replayLatch.countDown();
                    if (receivedSeqs.size() >= 3) {
                        liveLatch.countDown();
                    }
                }
            }
        }, url).get(5, TimeUnit.SECONDS);

        assertThat(replayLatch.await(5, TimeUnit.SECONDS)).isTrue();

        // Trigger one more live ball while connected
        BallDto b4 = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(6, 0, Ball.ExtraType.NONE, false, null, "6"));
        assertThat(liveLatch.await(5, TimeUnit.SECONDS)).isTrue();

        session.close();

        assertThat(receivedSeqs).containsExactly(b2.seq(), b3.seq(), b4.seq());
    }

    @Test
    void fiftyConcurrentWebSocketClientsReceiveBroadcastWithoutDropsOrDuplicates() throws Exception {
        simulatorEngine.resetMatchForLoop("demo");
        BallDto initial = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 0, Ball.ExtraType.NONE, false, null, "0"));

        int clientCount = 50;
        StandardWebSocketClient wsClient = new StandardWebSocketClient();
        List<WebSocketSession> sessions = Collections.synchronizedList(new ArrayList<>());
        ConcurrentHashMap<Integer, List<Integer>> clientSeqs = new ConcurrentHashMap<>();
        CountDownLatch allReceivedTwoLiveBalls = new CountDownLatch(clientCount);

        ExecutorService connectPool = Executors.newFixedThreadPool(16);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < clientCount; i++) {
            final int idx = i;
            clientSeqs.put(idx, Collections.synchronizedList(new ArrayList<>()));
            futures.add(connectPool.submit(() -> {
                try {
                    String url = "ws://localhost:" + port + "/ws?matchId=demo&since=" + initial.seq();
                    WebSocketSession sess = wsClient.execute(new TextWebSocketHandler() {
                        @Override
                        protected void handleTextMessage(WebSocketSession s, TextMessage message) throws Exception {
                            JsonNode node = objectMapper.readTree(message.getPayload());
                            if ("ball".equals(node.path("type").asText())) {
                                List<Integer> list = clientSeqs.get(idx);
                                list.add(node.get("seq").asInt());
                                if (list.size() == 2) {
                                    allReceivedTwoLiveBalls.countDown();
                                }
                            }
                        }
                    }, url).get(8, TimeUnit.SECONDS);
                    sessions.add(sess);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }));
        }
        for (Future<?> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        connectPool.shutdown();

        BallDto live1 = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(4, 0, Ball.ExtraType.NONE, false, null, "4"));
        BallDto live2 = simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));

        boolean completed = allReceivedTwoLiveBalls.await(10, TimeUnit.SECONDS);
        for (WebSocketSession s : sessions) {
            if (s.isOpen()) s.close();
        }

        assertThat(completed).isTrue();
        for (int i = 0; i < clientCount; i++) {
            assertThat(clientSeqs.get(i)).containsExactly(live1.seq(), live2.seq());
        }
    }

    @Test
    void predictionsLockOnOverStartPreventDuplicatesAndScoreLeaderboardCorrectly() throws Exception {
        predictionRepository.deleteAll();
        predictionScoreRepository.deleteAll();
        simulatorEngine.resetMatchForLoop("demo");

        User fan = userRepository.findByEmailIgnoreCase("fan@krikbuzz.live").orElseThrow();
        User admin = userRepository.findByEmailIgnoreCase("admin@krikbuzz.live").orElseThrow();
        String fanToken = jwtService.generateToken(fan);
        String adminToken = jwtService.generateToken(admin);

        // Fan predicts 6-10 for Innings 1, Over 1 before over starts -> 201
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"6-10\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bucket").value("6-10"));

        // Duplicate prediction for same over -> 409 Conflict
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"0-5\"}"))
                .andExpect(status().isConflict());

        // Admin also predicts 0-5 for Innings 1, Over 1 -> 201
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"0-5\"}"))
                .andExpect(status().isCreated());

        // Bowl 1 ball of Over 1 -> Over 1 is now locked!
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(4, 0, Ball.ExtraType.NONE, false, null, "4"));

        // New user tries to predict Over 1 after it started -> 409 Conflict
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"6-10\"}"))
                .andExpect(status().isConflict());

        // Complete Over 1 with 8 total runs (4 already + 1+1+1+1+0 = 8 runs -> bucket "6-10")
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1"));
        simulatorEngine.simulateSpecificOutcome("demo", new BallOutcome(0, 0, Ball.ExtraType.NONE, false, null, "0"));

        // Verify leaderboard: Fan predicted 6-10 -> 10 pts (#1); Admin predicted 0-5 (adjacent) -> 3 pts (#2)
        mockMvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaderboard[0].fanName").value(fan.getName()))
                .andExpect(jsonPath("$.leaderboard[0].totalPoints").value(10))
                .andExpect(jsonPath("$.leaderboard[0].correctPredictions").value(1))
                .andExpect(jsonPath("$.leaderboard[1].fanName").value(admin.getName()))
                .andExpect(jsonPath("$.leaderboard[1].totalPoints").value(3));
    }
}
