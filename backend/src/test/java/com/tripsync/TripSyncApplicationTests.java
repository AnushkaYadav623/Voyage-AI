package com.tripsync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.request.AIItineraryModificationRequest;
import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.exception.AIServiceException;
import com.tripsync.service.AIIntegrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest(properties = {
        "JWT_SECRET=VoyageAI-Test-Only-Secret-Key-At-Least-32-Bytes",
        "ai.service.url=http://ai-service.test",
        "ai.service.internal-api-key=contract-test-key",
        "ai.service.dev-mock-fallback-enabled=false"
})
@AutoConfigureMockMvc
class TripSyncApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AIIntegrationService aiIntegrationService;

    @Autowired
    private RestTemplate restTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void authenticationAndTripMembershipEndpointsWork() throws Exception {
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1' AND success = 1",
                Integer.class));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '2' AND success = 1",
                Integer.class));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '3' AND success = 1",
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
    void userProfileFieldsPersistAndAppearInAuthenticationResponses() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String email = "profile-" + suffix + "@example.test";
        String token = register("Profile Member", email);

        mockMvc.perform(put("/api/users/profile")
                        .header("Authorization", bearer(token))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Profile Member",
                                "profileImageUrl", "https://example.test/avatar.png",
                                "statusTag", "Ready to roam"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profileImageUrl").value("https://example.test/avatar.png"))
                .andExpect(jsonPath("$.data.statusTag").value("Ready to roam"));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusTag").value("Ready to roam"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "test-password-123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.profileImageUrl").value("https://example.test/avatar.png"))
                .andExpect(jsonPath("$.data.user.statusTag").value("Ready to roam"));
    }

    @Test
    void conflictAnalysisDetectsPreferenceDifferencesCallsAIAndPersistsResult() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String adminToken = register("Conflict Admin", "conflict-admin-" + suffix + "@example.test");
        MvcResult tripResult = mockMvc.perform(post("/api/trips")
                        .header("Authorization", bearer(adminToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("name", "Conflict Test Trip"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode trip = responseBody(tripResult).path("data");
        long tripId = trip.path("id").asLong();

        String memberToken = register("Conflict Member", "conflict-member-" + suffix + "@example.test");
        mockMvc.perform(post("/api/trips/join")
                        .header("Authorization", bearer(memberToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("invitationCode", trip.path("invitationCode").asText()))))
                .andExpect(status().isOk());

        long adminId = responseBody(mockMvc.perform(get("/api/users/me")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn()).path("data").path("id").asLong();
        long memberId = responseBody(mockMvc.perform(get("/api/users/me")
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk()).andReturn()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/trips/{tripId}/preferences", tripId)
                        .header("Authorization", bearer(adminToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "minBudget", 10000,
                                "maxBudget", 20000,
                                "travelPace", "RELAXED",
                                "dateRanges", List.of(Map.of("startDate", "2027-01-01", "endDate", "2027-01-03")),
                                "destinations", List.of("Kyoto"),
                                "interests", List.of("Culture")))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/trips/{tripId}/preferences", tripId)
                        .header("Authorization", bearer(memberToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "minBudget", 30000,
                                "maxBudget", 40000,
                                "travelPace", "PACKED",
                                "dateRanges", List.of(Map.of("startDate", "2027-02-01", "endDate", "2027-02-03")),
                                "destinations", List.of("Lisbon"),
                                "interests", List.of("Nightlife")))))
                .andExpect(status().isCreated());

        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        String expectedRequest = """
                {"trip_id":"%d","group_size":2,"currency":"INR","conflicts":[
                {"conflict_id":"budget-%d","category":"budget","severity":"high","members":[
                {"member_id":"%d"},{"member_id":"%d"}]},
                {"conflict_id":"dates-%d","category":"dates","severity":"high","members":[
                {"member_id":"%d"},{"member_id":"%d"}]},
                {"conflict_id":"travel-pace-%d","category":"travel_pace","severity":"medium","members":[
                {"member_id":"%d"},{"member_id":"%d"}]},
                {"conflict_id":"destination-%d","category":"destination","severity":"medium","members":[
                {"member_id":"%d"},{"member_id":"%d"}]},
                {"conflict_id":"destination_style-%d","category":"destination_style","severity":"medium","members":[
                {"member_id":"%d"},{"member_id":"%d"}]}],
                "group_preferences_summary":"2 trip members, 2 submitted preferences.","constraints":[]}
                """.formatted(
                tripId, tripId, adminId, memberId,
                tripId, adminId, memberId,
                tripId, adminId, memberId,
                tripId, adminId, memberId,
                tripId, adminId, memberId);
        String aiResponse = """
                {"request_id":"conflict-analysis-%d","trip_id":"%d","resolutions":[
                {"conflict_id":"budget-%d","category":"budget","analysis":"Budgets differ.",
                "underlying_reason":"Members have different spending limits.","alternatives":[
                {"option_number":1,"title":"Agree on a range","description":"Discuss a shared amount.",
                "advantages":["Shared plan"],"disadvantages":["Compromise"],"satisfied_preferences":[],
                "trade_offs":["Adjust budget"],"affected_members":["%d","%d"]}],
                "suggested_fair_solution":"Agree on a range.","reasoning":"Balances both budgets."}],
                "general_recommendations":["Discuss trade-offs together."],
                "disclaimer":"Advisory only.","generated_at":"2027-01-01T00:00:00Z"}
                """.formatted(tripId, tripId, tripId, adminId, memberId);
        server.expect(requestTo("http://ai-service.test/ai/resolve-conflicts"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("X-Internal-API-Key", "contract-test-key"))
                .andExpect(content().json(expectedRequest, JsonCompareMode.LENIENT))
                .andRespond(withSuccess(aiResponse, MediaType.APPLICATION_JSON));

        MvcResult analysisResult = mockMvc.perform(post("/api/trips/{tripId}/conflicts/analyze", tripId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.analysisId").isNumber())
                .andExpect(jsonPath("$.data.conflicts", hasSize(1)))
                .andExpect(jsonPath("$.data.suggestedCompromises", hasSize(1)))
                .andExpect(jsonPath("$.data.generalRecommendations[0]")
                        .value("Discuss trade-offs together."))
                .andReturn();

        long analysisId = responseBody(analysisResult).path("data").path("analysisId").asLong();
        assertTrue(analysisId > 0);
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trip_conflict_analyses WHERE trip_id = ? AND id = ?",
                Integer.class, tripId, analysisId));
        JsonNode storedRequest = objectMapper.readTree(jdbcTemplate.queryForObject(
                "SELECT request_payload FROM trip_conflict_analyses WHERE id = ?",
                String.class, analysisId));
        Set<String> storedCategories = new HashSet<>();
        storedRequest.path("conflicts").forEach(conflict ->
                storedCategories.add(conflict.path("category").asText()));
        assertEquals(Set.of("budget", "dates", "travel_pace", "destination", "destination_style"),
                storedCategories);
        server.verify();
    }

    @Test
    void tripEndpointsRequireAuthenticationAndHealthIsPublic() throws Exception {
        mockMvc.perform(get("/api/trips"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void aiBridgeMatchesFastApiContractsAndSurfacesHttpErrors() {
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        String recRequestJson = """
                {"trip_id":"42","group_size":2,"currency":"INR","departure_location":"Not specified",
                "start_date":"2026-07-01","end_date":"2026-07-03","duration_days":3,"min_budget":1000,
                "max_budget":3000,"interests":["culture"],"preferred_environments":[],"member_preferences":[],"activities":[],
                "accommodation_preference":"hotel","transport_preference":"rail","constraints":[]}
                """;
        String recResponseJson = """
                {"request_id":"rec-1","trip_id":"42","recommendations":[{"name":"Kyoto","country":"Japan",
                "description":"Cultural destination","suitability_score":0.93,"suitability_label":"Highly Suitable",
                "estimated_total_cost":2000,"estimated_per_person_cost":1000,"budget_compatibility":"within budget",
                "preference_match_details":["culture"],"main_attractions":["Kiyomizu-dera"],"advantages":["walkable"],
                "disadvantages":[],"reasons":["matches interests"],"assumptions":[]}],
                "group_size":2,"currency":"INR","disclaimer":"Advisory only.","generated_at":"2026-07-01T00:00:00Z"}
                """;
        server.expect(requestTo("http://ai-service.test/ai/recommend-destinations"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("X-Internal-API-Key", "contract-test-key"))
                .andExpect(content().json(recRequestJson, JsonCompareMode.STRICT))
                .andRespond(withSuccess(recResponseJson, MediaType.APPLICATION_JSON));

        AIRecommendationRequest recommendationRequest = AIRecommendationRequest.builder()
                .tripId("42")
                .groupSize(2)
                .currency("INR")
                .departureLocation("Not specified")
                .startDate(LocalDate.parse("2026-07-01"))
                .endDate(LocalDate.parse("2026-07-03"))
                .durationDays(3)
                .minBudget(new BigDecimal("1000"))
                .maxBudget(new BigDecimal("3000"))
                .interests(List.of("culture"))
                .preferredEnvironments(List.of())
                .memberPreferences(List.of())
                .activities(List.of())
                .accommodationPreference("hotel")
                .transportPreference("rail")
                .constraints(List.of())
                .build();

        String itineraryRequestJson = """
                {"trip_id":"42","destination":"Kyoto","country":"Japan","start_date":"2026-07-01",
                "end_date":"2026-07-01","duration_days":1,"num_travelers":2,"currency":"INR",
                "min_budget":200,"max_budget":500,"interests":["culture"],"activities":[],
                "food_preferences":[],"dietary_restrictions":[],"accommodation_preference":null,
                "transport_preference":null,"constraints":[]}
                """;
        String itineraryResponseJson = """
                {"request_id":"itin-1","trip_id":"42","destination":"Kyoto","country":"Japan","duration_days":1,
                "days":[{"day_number":1,"date":"2026-07-01",
                "morning":{"activity":"Temple visit","location":"Kyoto","description":"Visit a temple",
                "estimated_duration_hours":2,"estimated_cost":100,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "afternoon":{"activity":"Market","location":"Kyoto","description":"Explore a market",
                "estimated_duration_hours":2,"estimated_cost":50,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "evening":{"activity":"Dinner","location":"Kyoto","description":"Local dinner",
                "estimated_duration_hours":2,"estimated_cost":80,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "daily_estimated_cost":230,"notes":null}],
                "accommodation_suggestions":[],"budget_summary":{"total_estimated_cost":230,"per_person_cost":115,
                "accommodation_total":0,"transport_total":0,"food_total":0,"activity_total":230,
                "miscellaneous_total":0,"budget_status":"within_budget","budget_difference":270},
                "planning_notes":[],"assumptions":[],"disclaimer":"Advisory only.",
                "generated_at":"2026-07-01T00:00:00Z"}
                """;
        server.expect(requestTo("http://ai-service.test/ai/generate-itinerary"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("X-Internal-API-Key", "contract-test-key"))
                .andExpect(content().json(itineraryRequestJson, JsonCompareMode.STRICT))
                .andRespond(withSuccess(itineraryResponseJson, MediaType.APPLICATION_JSON));

        AIItineraryRequest itineraryRequest = AIItineraryRequest.builder()
                .tripId("42")
                .destination("Kyoto")
                .country("Japan")
                .startDate(LocalDate.parse("2026-07-01"))
                .endDate(LocalDate.parse("2026-07-01"))
                .durationDays(1)
                .numTravelers(2)
                .currency("INR")
                .minBudget(new BigDecimal("200"))
                .maxBudget(new BigDecimal("500"))
                .interests(List.of("culture"))
                .activities(List.of())
                .foodPreferences(List.of())
                .dietaryRestrictions(List.of())
                .accommodationPreference(null)
                .transportPreference(null)
                .constraints(List.of())
                .build();

        String conflictRequestJson = """
                {"trip_id":"42","group_size":2,"currency":"INR","conflicts":[{"conflict_id":"budget-42",
                "category":"budget","description":"Budget ranges differ","members":[
                {"member_id":"1","preference":"Budget 100-200","details":"A"},
                {"member_id":"2","preference":"Budget 500-700","details":"B"}],"severity":"high"}],
                "group_preferences_summary":"2 members","constraints":[]}
                """;
        String conflictResponseJson = """
                {"request_id":"conflict-1","trip_id":"42","resolutions":[{"conflict_id":"budget-42",
                "category":"budget","analysis":"Ranges do not overlap","underlying_reason":"Different limits",
                "alternatives":[{"option_number":1,"title":"Middle ground","description":"Discuss a budget",
                "advantages":["Shared decision"],"disadvantages":["Compromise"],"satisfied_preferences":["A","B"],
                "trade_offs":["Adjust budget"],"affected_members":["1","2"]}],
                "suggested_fair_solution":"Discuss a budget","reasoning":"Balances both limits"}],
                "general_recommendations":[],"disclaimer":"Not auto-resolved.",
                "generated_at":"2026-07-01T00:00:00Z"}
                """;
        server.expect(requestTo("http://ai-service.test/ai/resolve-conflicts"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("X-Internal-API-Key", "contract-test-key"))
                .andExpect(content().json(conflictRequestJson, JsonCompareMode.STRICT))
                .andRespond(withSuccess(conflictResponseJson, MediaType.APPLICATION_JSON));

        AIConflictRequest conflictRequest = AIConflictRequest.builder()
                .tripId("42")
                .groupSize(2)
                .currency("INR")
                .conflicts(List.of(AIConflictRequest.Conflict.builder()
                        .conflictId("budget-42")
                        .category("budget")
                        .description("Budget ranges differ")
                        .members(List.of(
                                AIConflictRequest.Member.builder().memberId("1").preference("Budget 100-200")
                                        .details("A").build(),
                                AIConflictRequest.Member.builder().memberId("2").preference("Budget 500-700")
                                        .details("B").build()))
                        .severity("high")
                        .build()))
                .groupPreferencesSummary("2 members")
                .constraints(List.of())
                .build();

        String modificationRequestJson = """
                {"trip_id":"42","destination":"Kyoto","country":"Japan","duration_days":1,
                "start_date":"2026-07-01","end_date":"2026-07-01","num_travelers":2,"currency":"INR",
                "current_itinerary":[{"day_number":1,"date":"2026-07-01",
                "morning":{"activity":"Temple visit","location":"Kyoto","description":"Visit a temple",
                "estimated_duration_hours":2,"estimated_cost":100,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "afternoon":{"activity":"Market","location":"Kyoto","description":"Explore a market",
                "estimated_duration_hours":2,"estimated_cost":50,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "evening":{"activity":"Dinner","location":"Kyoto","description":"Local dinner",
                "estimated_duration_hours":2,"estimated_cost":80,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "daily_estimated_cost":230,"notes":null}],
                "locked_activity_ids":[],"modification_type":"replace_activity",
                "modification_details":"Replace the afternoon activity.","budget_min":200,"budget_max":500,
                "preferences":[]}
                """;
        String modificationResponseJson = """
                {"request_id":"mod-1","trip_id":"42","modified_itinerary":[{"day_number":1,
                "date":"2026-07-01","morning":{"activity":"Temple visit","location":"Kyoto",
                "description":"Visit a temple","estimated_duration_hours":2,"estimated_cost":100,
                "transport_suggestion":null,"meal_suggestion":null,"leisure_suggestion":null},
                "afternoon":{"activity":"Cooking class","location":"Kyoto","description":"Cook local food",
                "estimated_duration_hours":2,"estimated_cost":50,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "evening":{"activity":"Dinner","location":"Kyoto","description":"Local dinner",
                "estimated_duration_hours":2,"estimated_cost":80,"transport_suggestion":null,
                "meal_suggestion":null,"leisure_suggestion":null},
                "daily_estimated_cost":230,"notes":null}],
                "changes_made":[{"day_number":1,"time_slot":"afternoon","original_activity":"Market",
                "new_activity":"Cooking class","reason":"Requested replacement"}],
                "budget_summary":{"total_estimated_cost":230,"per_person_cost":115,"accommodation_total":0,
                "transport_total":0,"food_total":0,"activity_total":230,"miscellaneous_total":0,
                "budget_status":"within_budget","budget_difference":270},
                "new_conflicts":[],"preserved_locked_activities":[],"disclaimer":"Advisory only.",
                "assumptions":[],"generated_at":"2026-07-01T00:00:00Z"}
                """;
        server.expect(requestTo("http://ai-service.test/ai/modify-itinerary"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("X-Internal-API-Key", "contract-test-key"))
                .andExpect(content().json(modificationRequestJson, JsonCompareMode.STRICT))
                .andRespond(withSuccess(modificationResponseJson, MediaType.APPLICATION_JSON));

        AIItineraryResponse.ItineraryDay currentDay = AIItineraryResponse.ItineraryDay.builder()
                .dayNumber(1)
                .date("2026-07-01")
                .morning(contractActivity("Temple visit", "Visit a temple", "100"))
                .afternoon(contractActivity("Market", "Explore a market", "50"))
                .evening(contractActivity("Dinner", "Local dinner", "80"))
                .dailyEstimatedCost(new BigDecimal("230"))
                .build();
        AIItineraryModificationRequest modificationRequest = AIItineraryModificationRequest.builder()
                .tripId("42")
                .destination("Kyoto")
                .country("Japan")
                .durationDays(1)
                .startDate(LocalDate.parse("2026-07-01"))
                .endDate(LocalDate.parse("2026-07-01"))
                .numTravelers(2)
                .currency("INR")
                .currentItinerary(List.of(currentDay))
                .lockedActivityIds(List.of())
                .modificationType("replace_activity")
                .modificationDetails("Replace the afternoon activity.")
                .budgetMin(new BigDecimal("200"))
                .budgetMax(new BigDecimal("500"))
                .preferences(List.of())
                .build();

        server.expect(requestTo("http://ai-service.test/ai/generate-itinerary"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("X-Internal-API-Key", "contract-test-key"))
                .andExpect(content().json(itineraryRequestJson, JsonCompareMode.STRICT))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\":\"AI unavailable\"}"));
        assertEquals("Kyoto", aiIntegrationService.getRecommendations(recommendationRequest)
                .getRecommendations().get(0).getName());
        assertEquals(1, aiIntegrationService.generateItinerary(itineraryRequest).getDays().size());
        assertEquals("budget", aiIntegrationService.analyzeConflicts(conflictRequest)
                .getResolutions().get(0).getCategory());
        assertEquals("Cooking class", aiIntegrationService.modifyItinerary(modificationRequest)
                .getModifiedItinerary().get(0).getAfternoon().getActivity());
        AIServiceException error = assertThrows(
                AIServiceException.class, () -> aiIntegrationService.generateItinerary(itineraryRequest));
        assertTrue(error.getMessage().contains("503"));
        server.verify();
    }

    @Test
    void mockFallbackRequiresExplicitDevelopmentFlag() {
        AIItineraryRequest request = AIItineraryRequest.builder()
                .tripId("42")
                .destination("Kyoto")
                .country("Japan")
                .startDate(LocalDate.parse("2026-07-01"))
                .endDate(LocalDate.parse("2026-07-01"))
                .durationDays(1)
                .numTravelers(2)
                .currency("INR")
                .minBudget(BigDecimal.ZERO)
                .maxBudget(BigDecimal.ZERO)
                .interests(List.of())
                .activities(List.of())
                .foodPreferences(List.of())
                .dietaryRestrictions(List.of())
                .constraints(List.of())
                .build();

        RestTemplate disabledTemplate = new RestTemplate();
        MockRestServiceServer disabledServer = MockRestServiceServer.bindTo(disabledTemplate).build();
        AIIntegrationService disabledService = configuredAIService(disabledTemplate, false);
        disabledServer.expect(requestTo("http://ai-service.test/ai/generate-itinerary"))
                .andRespond(clientRequest -> {
                    throw new IOException("offline");
                });
        assertThrows(AIServiceException.class, () -> disabledService.generateItinerary(request));
        disabledServer.verify();

        RestTemplate enabledTemplate = new RestTemplate();
        MockRestServiceServer enabledServer = MockRestServiceServer.bindTo(enabledTemplate).build();
        AIIntegrationService enabledService = configuredAIService(enabledTemplate, true);
        enabledServer.expect(requestTo("http://ai-service.test/ai/generate-itinerary"))
                .andRespond(clientRequest -> {
                    throw new IOException("offline");
                });
        assertNotNull(enabledService.generateItinerary(request).getDays());
        enabledServer.verify();
    }

    private AIIntegrationService configuredAIService(RestTemplate template, boolean enableMockFallback) {
        AIIntegrationService service = new AIIntegrationService(template);
        ReflectionTestUtils.setField(service, "aiServiceUrl", "http://ai-service.test");
        ReflectionTestUtils.setField(service, "internalApiKey", "contract-test-key");
        ReflectionTestUtils.setField(service, "devMockFallbackEnabled", enableMockFallback);
        return service;
    }

    @Test
    void collaborativeResourcesAreSharedAndStrictlyScoped() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String adminToken = register("Poll Admin", "poll-admin-" + suffix + "@example.test");
        MvcResult tripResult = mockMvc.perform(post("/api/trips")
                        .header("Authorization", bearer(adminToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Collaborative Test Trip",
                                "description", "Verifies shared collaboration data"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode trip = responseBody(tripResult).path("data");
        long tripId = trip.path("id").asLong();

        String memberToken = register("Poll Member", "poll-member-" + suffix + "@example.test");
        mockMvc.perform(post("/api/trips/join")
                        .header("Authorization", bearer(memberToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("invitationCode", trip.path("invitationCode").asText()))))
                .andExpect(status().isOk());

        MvcResult pollResult = mockMvc.perform(post("/api/trips/{tripId}/polls", tripId)
                        .header("Authorization", bearer(adminToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "question", "Which destination should we choose?",
                                "pollType", "DESTINATION",
                                "options", List.of("Kyoto", "Lisbon")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();
        JsonNode poll = responseBody(pollResult).path("data");
        long pollId = poll.path("id").asLong();
        long optionId = poll.path("options").get(0).path("id").asLong();

        mockMvc.perform(get("/api/trips/{tripId}/polls", tripId)
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].id").value(pollId));

        mockMvc.perform(post("/api/trips/{tripId}/polls/{pollId}/votes", tripId, pollId)
                        .header("Authorization", bearer(memberToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("optionId", optionId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.selectedOptionId").value(optionId))
                .andExpect(jsonPath("$.data.options[0].voters[0].name").value("Poll Member"))
                .andExpect(jsonPath("$.data.options[0].voters[0].userId").isNumber());

        mockMvc.perform(get("/api/trips/{tripId}/polls/{pollId}", tripId, pollId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.options[0].voteCount").value(1))
                .andExpect(jsonPath("$.data.options[0].voters", hasSize(1)));

        MvcResult expenseResult = mockMvc.perform(post("/api/trips/{tripId}/expenses", tripId)
                        .header("Authorization", bearer(adminToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "description", "Shared train tickets",
                                "amount", new java.math.BigDecimal("24.00"),
                                "category", "transport",
                                "splitType", "EQUAL"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.splits", hasSize(2)))
                .andReturn();
        long expenseId = responseBody(expenseResult).path("data").path("id").asLong();

        mockMvc.perform(get("/api/trips/{tripId}/expenses", tripId)
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].splits", hasSize(2)))
                .andExpect(jsonPath("$.data[0].splits[0].shareAmount").value(12.0));

        MvcResult settlementResult = mockMvc.perform(patch("/api/trips/{tripId}/expenses/{expenseId}/settle", tripId, expenseId)
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode settledSplits = responseBody(settlementResult).path("data").path("splits");
        long settledSplitCount = 0;
        for (JsonNode split : settledSplits) {
            if (split.path("isSettled").asBoolean()) settledSplitCount++;
        }
        assertEquals(1L, settledSplitCount);

        MvcResult memberNotificationsResult = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andReturn();
        mockMvc.perform(get("/api/notifications").param("unreadOnly", "true")
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].isRead").value(false));
        JsonNode memberNotifications = responseBody(memberNotificationsResult).path("data");
        long memberNotificationId = memberNotifications.get(0).path("id").asLong();
        assertEquals(2, responseBody(mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk()).andReturn()).path("data").path("count").asLong());
        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));

        String outsiderToken = register("Outsider", "outsider-" + suffix + "@example.test");
        mockMvc.perform(get("/api/trips/{tripId}/polls", tripId)
                        .header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trips/{tripId}/expenses", tripId)
                        .header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/trips/{tripId}/polls/{pollId}/votes", tripId, pollId)
                        .header("Authorization", bearer(outsiderToken))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("optionId", optionId))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/notifications/{notificationId}/read", memberNotificationId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/notifications/{notificationId}/read", memberNotificationId)
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isRead").value(true));
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(1));
    }

    private com.tripsync.dto.response.AIItineraryResponse.TimeSlotActivity contractActivity(
            String activity, String description, String cost) {
        return com.tripsync.dto.response.AIItineraryResponse.TimeSlotActivity.builder()
                .activity(activity)
                .location("Kyoto")
                .description(description)
                .estimatedDurationHours(2.0)
                .estimatedCost(new BigDecimal(cost))
                .build();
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
