package com.tripsync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "JWT_SECRET=VoyageAI-Test-Only-Secret-Key-At-Least-32-Bytes")
@AutoConfigureMockMvc
class TripSyncApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void authenticationAndTripMembershipEndpointsWork() throws Exception {
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1' AND success = 1",
                Integer.class));

        String suffix = UUID.randomUUID().toString();
        String adminToken = register("Trip Admin", "admin-" + suffix + "@example.test");

        MvcResult createTripResult = mockMvc.perform(post("/api/trips")
                        .header("Authorization", bearer(adminToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Migration Test Trip",
                                "description", "Verifies migration-backed trip workflows"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode tripData = responseBody(createTripResult).path("data");
        long tripId = tripData.path("id").asLong();
        String invitationCode = tripData.path("invitationCode").asText();

        mockMvc.perform(get("/api/trips/{tripId}/members", tripId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)));

        String memberEmail = "member-" + suffix + "@example.test";
        String memberToken = register("Trip Member", memberEmail);

        mockMvc.perform(post("/api/trips/join")
                        .header("Authorization", bearer(memberToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("invitationCode", invitationCode))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/trips/{tripId}/members", tripId)
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)));

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", memberEmail,
                                "password", "test-password-123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void tripEndpointsRequireAuthenticationAndHealthIsPublic() throws Exception {
        mockMvc.perform(get("/api/trips"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    private String register(String name, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "email", email,
                                "password", "test-password-123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        return responseBody(result).path("data").path("token").asText();
    }

    private JsonNode responseBody(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
