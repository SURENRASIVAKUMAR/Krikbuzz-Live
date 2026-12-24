package com.krikbuzz.live;

import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.ChatMessageRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatAndModerationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void chatBlocksAbusiveMessagesWith422AndEnforcesFivePerTenSecondsRateLimit() throws Exception {
        chatMessageRepository.deleteAll();
        User fan = userRepository.findByEmailIgnoreCase("fan@krikbuzz.live").orElseThrow();
        User admin = userRepository.findByEmailIgnoreCase("admin@krikbuzz.live").orElseThrow();
        String fanToken = jwtService.generateToken(fan);
        String adminToken = jwtService.generateToken(admin);

        // 1. Abusive message -> HTTP 422 and NOT stored in DB
        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"You are a total idiot, kill yourself\"}"))
                .andExpect(status().isUnprocessableEntity());

        assertThat(chatMessageRepository.findTop100ByMatchIdOrderByCreatedAtDesc("demo")).isEmpty();

        // 2. Normal cricket chat -> 5 messages succeed, 6th within 10s hits 429 Too Many Requests
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/matches/demo/chat")
                            .header("Authorization", "Bearer " + fanToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\":\"Great shot #" + i + "!\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.userName").value(fan.getName()));
        }

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Message 6 should be rate limited\"}"))
                .andExpect(status().isTooManyRequests());

        mockMvc.perform(get("/api/matches/demo/chat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages.length()").value(5));
    }
}
