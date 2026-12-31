package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.request.AIItineraryModificationRequest;
import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.AIItineraryModificationResponse;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.dto.response.AIRecommendationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AIIntegrationServiceTest {

    @Test
    void recommendationRequestAndResponseMatchPythonSchema() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AIIntegrationService service = serviceWith(restTemplate);

        server.expect(requestTo("http://ai-service/ai/recommend-destinations"))
                .andExpect(method(POST))
                .andExpect(header("X-Internal-API-Key", "shared-secret"))
                .andExpect(content().json("""
                        {
                          "trip_id": "17",
                          "group_size": 3,
                          "currency": "INR",
                          "departure_location": "Delhi",
                          "start_date": "2027-01-10",
                          "end_date": "2027-01-12",
                          "duration_days": 3,
                          "min_budget": 1000.00,
                          "max_budget": 9000.00,
                          "interests": ["Food", "Nature"],
                          "preferred_environments": ["coastal"],
                          "activities": ["hiking"],
                          "food_preferences": ["Vegetarian"],
                          "shopping_preferences": ["Local markets"],
                          "needs_alone_time": true,
                          "accommodation_preference": "hotel",
                          "transport_preference": "train",
                          "constraints": ["vegetarian"]
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "request_id": "req-rec",
                          "trip_id": "17",
                          "recommendations": [{
                            "name": "Goa",
                            "country": "India",
                            "description": "Coastal destination",
                            "suitability_score": 0.91,
                            "suitability_label": "Highly Suitable",
                            "estimated_total_cost": 8000.0,
                            "estimated_per_person_cost": 2666.67,
                            "budget_compatibility": "within budget",
                            "preference_match_details": ["Food"],
                            "main_attractions": ["Beach"],
                            "advantages": ["Coast"],
                            "disadvantages": [],
                            "reasons": ["Fits preferences"],
                            "assumptions": ["Estimated prices"]
                          }],
                          "group_size": 3,
                          "currency": "INR",
                          "disclaimer": "Estimate",
                          "generated_at": "2027-01-01T00:00:00Z"
                        }
                        """, APPLICATION_JSON));

        AIRecommendationResponse response = service.getRecommendations(AIRecommendationRequest.builder()
                .tripId("17").groupSize(3).currency("INR").departureLocation("Delhi")
                .startDate(LocalDate.parse("2027-01-10")).endDate(LocalDate.parse("2027-01-12"))
                .durationDays(3).minBudget(new BigDecimal("1000.00")).maxBudget(new BigDecimal("9000.00"))
                .interests(List.of("Food", "Nature")).preferredEnvironments(List.of("coastal"))
                .activities(List.of("hiking"))
                .foodPreferences(List.of("Vegetarian"))
                .shoppingPreferences(List.of("Local markets"))
                .needsAloneTime(true)
                .accommodationPreference("hotel")
                .transportPreference("train").constraints(List.of("vegetarian"))
                .build());

        assertEquals("req-rec", response.getRequestId());
        assertEquals(0.91, response.getRecommendations().get(0).getSuitabilityScore());
        assertEquals(2666.67, response.getRecommendations().get(0).getEstimatedPerPersonCost());
        server.verify();
    }

    @Test
    void itineraryRequestAndResponseMatchPythonSchema() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AIIntegrationService service = serviceWith(restTemplate);

        server.expect(requestTo("http://ai-service/ai/generate-itinerary"))
                .andExpect(method(POST))
                .andExpect(header("X-Internal-API-Key", "shared-secret"))
                .andExpect(content().json("""
                        {
                          "trip_id": "17",
                          "destination": "Goa",
                          "country": "India",
                          "start_date": "2027-01-10",
                          "end_date": "2027-01-12",
                          "duration_days": 3,
                          "num_travelers": 3,
                          "currency": "INR",
                          "min_budget": 0,
                          "max_budget": 9000,
                          "interests": ["Food"],
                          "activities": ["beach"],
                          "food_preferences": ["vegetarian"],
                          "shopping_preferences": ["local markets"],
                          "needs_alone_time": true,
                          "dietary_restrictions": [],
                          "accommodation_preference": "hotel",
                          "transport_preference": "train",
                          "constraints": []
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "request_id": "req-itin",
                          "trip_id": "17",
                          "destination": "Goa",
                          "country": "India",
                          "duration_days": 1,
                          "days": [{
                            "day_number": 1,
                            "date": "2027-01-10",
                            "morning": {
                              "activity": "Beach walk",
                              "location": "Goa",
                              "description": "Walk along the coast",
                              "estimated_duration_hours": 2.0,
                              "estimated_cost": 100.0,
                              "transport_suggestion": "Walk",
                              "meal_suggestion": "Breakfast",
                              "leisure_suggestion": null
                            },
                            "afternoon": {
                              "activity": "Local lunch",
                              "location": "Goa",
                              "description": "Eat locally",
                              "estimated_duration_hours": 1.0,
                              "estimated_cost": 200.0,
                              "transport_suggestion": null,
                              "meal_suggestion": "Lunch",
                              "leisure_suggestion": null
                            },
                            "evening": {
                              "activity": "Sunset",
                              "location": "Goa",
                              "description": "Watch sunset",
                              "estimated_duration_hours": 1.0,
                              "estimated_cost": 0.0,
                              "transport_suggestion": null,
                              "meal_suggestion": null,
                              "leisure_suggestion": "Relax"
                            },
                            "daily_estimated_cost": 300.0,
                            "notes": "Bring water"
                          }],
                          "accommodation_suggestions": [{
                            "type": "Hotel",
                            "description": "Near the beach",
                            "estimated_nightly_cost": 2000.0,
                            "notes": "Book ahead"
                          }],
                          "budget_summary": {
                            "total_estimated_cost": 300.0,
                            "per_person_cost": 100.0,
                            "accommodation_total": 0.0,
                            "transport_total": 0.0,
                            "food_total": 200.0,
                            "activity_total": 100.0,
                            "miscellaneous_total": 0.0,
                            "budget_status": "within_budget",
                            "budget_difference": 8700.0
                          },
                          "planning_notes": ["Sample note"],
                          "assumptions": ["Estimate"],
                          "disclaimer": "Estimate only",
                          "generated_at": "2027-01-01T00:00:00Z"
                        }
                        """, APPLICATION_JSON));

        AIItineraryResponse response = service.generateItinerary(AIItineraryRequest.builder()
                .tripId("17").destination("Goa").country("India")
                .startDate(LocalDate.parse("2027-01-10")).endDate(LocalDate.parse("2027-01-12"))
                .durationDays(3).numTravelers(3).currency("INR")
                .minBudget(BigDecimal.ZERO).maxBudget(new BigDecimal("9000"))
                .interests(List.of("Food")).activities(List.of("beach"))
                .foodPreferences(List.of("vegetarian"))
                .shoppingPreferences(List.of("local markets")).needsAloneTime(true)
                .dietaryRestrictions(List.of())
                .accommodationPreference("hotel").transportPreference("train")
                .constraints(List.of()).build());

        assertEquals("req-itin", response.getRequestId());
        assertEquals("Beach walk", response.getDays().get(0).getMorning().getActivity());
        assertEquals(300.0, response.getBudgetSummary().getTotalEstimatedCost());
        assertEquals(2000.0, response.getAccommodationSuggestions().get(0).getEstimatedNightlyCost());
        server.verify();
    }

    @Test
    void conflictRequestAndResponseMatchPythonSchema() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AIIntegrationService service = serviceWith(restTemplate);

        server.expect(requestTo("http://ai-service/ai/resolve-conflicts"))
                .andExpect(method(POST))
                .andExpect(header("X-Internal-API-Key", "shared-secret"))
                .andExpect(content().json("""
                        {
                          "trip_id": "17",
                          "group_size": 2,
                          "currency": "INR",
                          "conflicts": [{
                            "conflict_id": "budget",
                            "category": "budget",
                            "description": "Different budget priorities",
                            "members": [
                              {
                                "member_id": "1",
                                "preference": "Low spend",
                                "details": "Member A",
                                "food_preferences": ["Vegetarian"],
                                "shopping_preferences": ["Local markets"],
                                "needs_alone_time": true
                              },
                              {
                                "member_id": "2",
                                "preference": "Premium stay",
                                "details": null,
                                "food_preferences": [],
                                "shopping_preferences": [],
                                "needs_alone_time": false
                              }
                            ],
                            "severity": "medium"
                          }],
                          "group_preferences_summary": "Two travelers",
                          "constraints": []
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "request_id": "req-conflict",
                          "trip_id": "17",
                          "resolutions": [{
                            "conflict_id": "budget",
                            "category": "budget",
                            "analysis": "Members have different budgets",
                            "underlying_reason": "Different spending limits",
                            "alternatives": [{
                              "option_number": 1,
                              "title": "Mid-range",
                              "description": "Choose a moderate shared hotel",
                              "advantages": ["Shared plan"],
                              "disadvantages": ["Not the cheapest"],
                              "satisfied_preferences": ["Comfort"],
                              "trade_offs": ["Some premium choices omitted"],
                              "affected_members": ["1", "2"]
                            }],
                            "suggested_fair_solution": "Choose the mid-range stay",
                            "reasoning": "Balances both preferences"
                          }],
                          "general_recommendations": ["Discuss optional extras"],
                          "disclaimer": "Advisory only",
                          "generated_at": "2027-01-01T00:00:00Z"
                        }
                        """, APPLICATION_JSON));

        AIConflictResponse response = service.analyzeConflicts(AIConflictRequest.builder()
                .tripId("17").groupSize(2).currency("INR")
                .conflicts(List.of(AIConflictRequest.Conflict.builder()
                        .conflictId("budget").category("budget")
                        .description("Different budget priorities")
                        .severity("medium")
                        .members(List.of(
                                AIConflictRequest.ConflictMember.builder()
                                        .memberId("1").preference("Low spend").details("Member A")
                                        .foodPreferences(List.of("Vegetarian"))
                                        .shoppingPreferences(List.of("Local markets"))
                                        .needsAloneTime(true)
                                        .build(),
                                AIConflictRequest.ConflictMember.builder()
                                        .memberId("2").preference("Premium stay").foodPreferences(List.of())
                                        .shoppingPreferences(List.of()).needsAloneTime(false).build()))
                        .build()))
                .groupPreferencesSummary("Two travelers").constraints(List.of()).build());

        assertEquals("req-conflict", response.getRequestId());
        assertEquals("Mid-range", response.getResolutions().get(0).getAlternatives().get(0).getTitle());
        assertEquals("1", response.getResolutions().get(0).getAlternatives().get(0)
                .getAffectedMembers().get(0));
        server.verify();
    }

    @Test
    void modificationRequestAndResponseMatchPythonSchema() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AIIntegrationService service = serviceWith(restTemplate);

        server.expect(requestTo("http://ai-service/ai/modify-itinerary"))
                .andExpect(method(POST))
                .andExpect(header("X-Internal-API-Key", "shared-secret"))
                .andExpect(content().json("""
                        {
                          "trip_id": "17",
                          "destination": "Goa",
                          "country": "India",
                          "duration_days": 1,
                          "start_date": "2027-01-10",
                          "end_date": "2027-01-10",
                          "num_travelers": 2,
                          "currency": "INR",
                          "current_itinerary": [{
                            "day_number": 1,
                            "date": "2027-01-10",
                            "morning": {
                              "activity": "Beach walk", "location": "Goa",
                              "description": "Walk", "estimated_duration_hours": 2.0,
                              "estimated_cost": 100.0, "transport_suggestion": null,
                              "meal_suggestion": null, "leisure_suggestion": null
                            },
                            "afternoon": {
                              "activity": "Lunch", "location": "Goa",
                              "description": "Eat", "estimated_duration_hours": 1.0,
                              "estimated_cost": 100.0, "transport_suggestion": null,
                              "meal_suggestion": null, "leisure_suggestion": null
                            },
                            "evening": {
                              "activity": "Dinner", "location": "Goa",
                              "description": "Eat", "estimated_duration_hours": 1.0,
                              "estimated_cost": 100.0, "transport_suggestion": null,
                              "meal_suggestion": null, "leisure_suggestion": null
                            },
                            "daily_estimated_cost": 300.0,
                            "notes": null
                          }],
                          "locked_activity_ids": ["day_1_morning"],
                          "modification_type": "budget_change",
                          "modification_details": "Stay under budget",
                          "budget_min": 0,
                          "budget_max": 5000,
                          "preferences": ["vegetarian"]
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "request_id": "req-mod",
                          "trip_id": "17",
                          "modified_itinerary": [{
                            "day_number": 1,
                            "date": "2027-01-10",
                            "morning": {
                              "activity": "Beach walk", "location": "Goa",
                              "description": "Walk", "estimated_duration_hours": 2.0,
                              "estimated_cost": 100.0, "transport_suggestion": null,
                              "meal_suggestion": null, "leisure_suggestion": null
                            },
                            "afternoon": {
                              "activity": "Local lunch", "location": "Goa",
                              "description": "Eat locally", "estimated_duration_hours": 1.0,
                              "estimated_cost": 100.0, "transport_suggestion": null,
                              "meal_suggestion": null, "leisure_suggestion": null
                            },
                            "evening": {
                              "activity": "Dinner", "location": "Goa",
                              "description": "Eat", "estimated_duration_hours": 1.0,
                              "estimated_cost": 100.0, "transport_suggestion": null,
                              "meal_suggestion": null, "leisure_suggestion": null
                            },
                            "daily_estimated_cost": 300.0,
                            "notes": null
                          }],
                          "changes_made": [{
                            "day_number": 1,
                            "time_slot": "afternoon",
                            "original_activity": "Lunch",
                            "new_activity": "Local lunch",
                            "reason": "Lower cost"
                          }],
                          "budget_summary": {
                            "total_estimated_cost": 300.0,
                            "per_person_cost": 150.0,
                            "accommodation_total": 0.0,
                            "transport_total": 0.0,
                            "food_total": 100.0,
                            "activity_total": 200.0,
                            "miscellaneous_total": 0.0,
                            "budget_status": "within_budget",
                            "budget_difference": 4700.0
                          },
                          "new_conflicts": [],
                          "preserved_locked_activities": ["day_1_morning"],
                          "disclaimer": "Estimate",
                          "assumptions": ["Estimate"],
                          "generated_at": "2027-01-01T00:00:00Z"
                        }
                        """, APPLICATION_JSON));

        AIItineraryResponse.Activity activity = AIItineraryResponse.Activity.builder()
                .activity("Beach walk").location("Goa").description("Walk")
                .estimatedDurationHours(2.0).estimatedCost(100.0).build();
        AIItineraryResponse.DayPlan day = AIItineraryResponse.DayPlan.builder()
                .dayNumber(1).date("2027-01-10").morning(activity)
                .afternoon(AIItineraryResponse.Activity.builder()
                        .activity("Lunch").location("Goa").description("Eat")
                        .estimatedDurationHours(1.0).estimatedCost(100.0).build())
                .evening(AIItineraryResponse.Activity.builder()
                        .activity("Dinner").location("Goa").description("Eat")
                        .estimatedDurationHours(1.0).estimatedCost(100.0).build())
                .dailyEstimatedCost(300.0).build();

        AIItineraryModificationResponse response = service.modifyItinerary(
                AIItineraryModificationRequest.builder()
                        .tripId("17").destination("Goa").country("India").durationDays(1)
                        .startDate(LocalDate.parse("2027-01-10")).endDate(LocalDate.parse("2027-01-10"))
                        .numTravelers(2).currency("INR").currentItinerary(List.of(day))
                        .lockedActivityIds(List.of("day_1_morning"))
                        .modificationType("budget_change").modificationDetails("Stay under budget")
                        .budgetMin(BigDecimal.ZERO).budgetMax(new BigDecimal("5000"))
                        .preferences(List.of("vegetarian")).build());

        assertEquals("req-mod", response.getRequestId());
        assertEquals("Local lunch", response.getModifiedItinerary().get(0).getAfternoon().getActivity());
        assertEquals("day_1_morning", response.getPreservedLockedActivities().get(0));
        server.verify();
    }

    private AIIntegrationService serviceWith(RestTemplate restTemplate) {
        AIIntegrationService service = new AIIntegrationService(restTemplate);
        ReflectionTestUtils.setField(service, "aiServiceUrl", "http://ai-service");
        ReflectionTestUtils.setField(service, "aiServiceApiKey", "shared-secret");
        return service;
    }
}
