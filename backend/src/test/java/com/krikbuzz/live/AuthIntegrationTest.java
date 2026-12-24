package com.krikbuzz.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void signupAssignsFanRoleHashesPasswordAndAuthenticates() throws Exception {
        String payload = """
                {
                  "email": "testfan@krikbuzz.live",
                  "password": "Password123!",
                  "name": "Test Fan"
                }
                """;

        MvcResult signupRes = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("testfan@krikbuzz.live"))
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andReturn();

        JsonNode json = objectMapper.readTree(signupRes.getResponse().getContentAsString());
        String token = json.get("token").asText();

        User saved = userRepository.findByEmailIgnoreCase("testfan@krikbuzz.live").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.FAN);
        assertThat(saved.getPasswordHash()).isNotEqualTo("Password123!");
        assertThat(saved.getPasswordHash()).startsWith("$2");

        // Unauthenticated /api/auth/me -> 401
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // Authenticated /api/auth/me -> 200
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("testfan@krikbuzz.live"));

        // Fan cannot call admin simulate endpoint -> 403
        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // Login with valid password succeeds
        String loginPayload = """
                {
                  "email": "testfan@krikbuzz.live",
                  "password": "Password123!"
                }
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.name").value("Test Fan"));

        // Login with wrong password fails -> 401
        String badLoginPayload = """
                {
                  "email": "testfan@krikbuzz.live",
                  "password": "WrongPassword"
                }
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badLoginPayload))
                .andExpect(status().isUnauthorized());

        // Unauthenticated /api/matches/demo/predictions/me must return 401 (never 500)
        mockMvc.perform(get("/api/matches/demo/predictions/me"))
                .andExpect(status().isUnauthorized());
    }
}
