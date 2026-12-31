package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.request.AIItineraryModificationRequest;
import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.request.AITravelComparisonRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.AIItineraryModificationResponse;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.dto.response.AIRecommendationResponse;
import com.tripsync.dto.response.AITravelComparisonResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class AIIntegrationService {

    private static final Logger logger = LoggerFactory.getLogger(AIIntegrationService.class);

    private final RestTemplate restTemplate;

    @Value("${ai.service.url:http://localhost:8000}")
    private String aiServiceUrl;

    @Value("${ai.service.api-key}")
    private String aiServiceApiKey;

    public AIIntegrationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public AIRecommendationResponse getRecommendations(AIRecommendationRequest request) {
        try {
            return postToAiService(
                    "/ai/recommend-destinations", request, AIRecommendationResponse.class);
        } catch (RestClientException exception) {
            logger.warn("AI service unavailable for destination recommendations: {}", exception.getMessage());
            return generateMockRecommendations(request);
        }
    }

    public AIItineraryResponse generateItinerary(AIItineraryRequest request) {
        try {
            return postToAiService("/ai/generate-itinerary", request, AIItineraryResponse.class);
        } catch (RestClientException exception) {
            logger.warn("AI service unavailable for itinerary generation: {}", exception.getMessage());
            return generateMockItinerary(request);
        }
    }

    public AIConflictResponse analyzeConflicts(AIConflictRequest request) {
        try {
            return postToAiService("/ai/resolve-conflicts", request, AIConflictResponse.class);
        } catch (RestClientException exception) {
            logger.warn("AI service unavailable for conflict resolution: {}", exception.getMessage());
            return generateMockConflicts(request);
        }
    }

    public AIItineraryModificationResponse modifyItinerary(AIItineraryModificationRequest request) {
        try {
            return postToAiService("/ai/modify-itinerary", request, AIItineraryModificationResponse.class);
        } catch (RestClientException exception) {
            logger.warn("AI service unavailable for itinerary modification: {}", exception.getMessage());
            return generateMockModification(request);
        }
    }

    public AITravelComparisonResponse compareTravelOptions(AITravelComparisonRequest request) {
        try {
            return postToAiService(
                    "/ai/compare-travel-options", request, AITravelComparisonResponse.class);
        } catch (RestClientException exception) {
            logger.error("AI service unavailable for travel comparison: {}", exception.getMessage());
            throw new com.tripsync.exception.AIServiceException(
                    "AI travel comparison is temporarily unavailable", exception);
        }
    }

    private <T> T postToAiService(String path, Object request, Class<T> responseType) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Internal-API-Key", aiServiceApiKey);
        return restTemplate.postForObject(
                aiServiceUrl + path, new HttpEntity<>(request, headers), responseType);
    }

    private AIRecommendationResponse generateMockRecommendations(AIRecommendationRequest request) {
        List<AIRecommendationResponse.RecommendedDestination> recommendations = List.of(
                AIRecommendationResponse.RecommendedDestination.builder()
                        .name("Goa").country("India")
                        .description("A coastal destination known for beaches and local culture.")
                        .suitabilityScore(0.92).suitabilityLabel("Highly Suitable")
                        .estimatedTotalCost(25000.0).estimatedPerPersonCost(12500.0)
                        .budgetCompatibility("Within the requested budget")
                        .preferenceMatchDetails(List.of("Beaches", "Food"))
                        .mainAttractions(List.of("Baga Beach", "Fort Aguada"))
                        .advantages(List.of("Coastal activities", "Local cuisine"))
                        .disadvantages(List.of())
                        .reasons(List.of("Matches the submitted group interests"))
                        .assumptions(List.of("Costs are estimates"))
                        .build(),
                AIRecommendationResponse.RecommendedDestination.builder()
                        .name("Manali").country("India")
                        .description("A mountain destination with outdoor activities.")
                        .suitabilityScore(0.78).suitabilityLabel("Suitable")
                        .estimatedTotalCost(20000.0).estimatedPerPersonCost(10000.0)
                        .budgetCompatibility("Within the requested budget")
                        .preferenceMatchDetails(List.of("Adventure", "Nature"))
                        .mainAttractions(List.of("Solang Valley", "Old Manali"))
                        .advantages(List.of("Outdoor activities"))
                        .disadvantages(List.of())
                        .reasons(List.of("Offers an alternative environment"))
                        .assumptions(List.of("Costs are estimates"))
                        .build());
        return AIRecommendationResponse.builder()
                .requestId("mock")
                .tripId(request.getTripId())
                .recommendations(recommendations)
                .groupSize(request.getGroupSize())
                .currency(request.getCurrency())
                .disclaimer("Development fallback recommendations; confirm all details independently.")
                .generatedAt(java.time.Instant.now().toString())
                .build();
    }

    private AIItineraryResponse generateMockItinerary(AIItineraryRequest request) {
        int dayCount = request.getDurationDays();
        List<AIItineraryResponse.DayPlan> days = new ArrayList<>();
        for (int index = 0; index < dayCount; index++) {
            LocalDate date = request.getStartDate().plusDays(index);
            days.add(AIItineraryResponse.DayPlan.builder()
                    .dayNumber(index + 1)
                    .date(date.toString())
                    .morning(mockActivity("Explore local attractions", request.getDestination(), 500.0))
                    .afternoon(mockActivity("Visit a local landmark", request.getDestination(), 1000.0))
                    .evening(mockActivity("Enjoy a group dinner", request.getDestination(), 1500.0))
                    .dailyEstimatedCost(3000.0)
                    .notes("Development fallback itinerary")
                    .build());
        }
        return AIItineraryResponse.builder()
                .requestId("mock")
                .tripId(request.getTripId())
                .destination(request.getDestination())
                .country(request.getCountry())
                .durationDays(dayCount)
                .days(days)
                .accommodationSuggestions(List.of())
                .budgetSummary(mockBudgetSummary(dayCount * 3000.0, request.getNumTravelers()))
                .planningNotes(List.of("Generated using development fallback data"))
                .assumptions(List.of("Costs and schedules are illustrative"))
                .disclaimer("Development fallback itinerary; verify all details independently.")
                .generatedAt(java.time.Instant.now().toString())
                .build();
    }

    private AIItineraryModificationResponse generateMockModification(
            AIItineraryModificationRequest request) {
        double totalCost = request.getCurrentItinerary().stream()
                .map(AIItineraryResponse.DayPlan::getDailyEstimatedCost)
                .filter(java.util.Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum();
        return AIItineraryModificationResponse.builder()
                .requestId("mock")
                .tripId(request.getTripId())
                .modifiedItinerary(request.getCurrentItinerary())
                .changesMade(List.of())
                .budgetSummary(mockBudgetSummary(totalCost, request.getNumTravelers()))
                .newConflicts(List.of())
                .preservedLockedActivities(request.getLockedActivityIds())
                .disclaimer("Development fallback; no AI itinerary changes were applied.")
                .assumptions(List.of("Existing itinerary retained"))
                .generatedAt(java.time.Instant.now().toString())
                .build();
    }

    private AIItineraryResponse.Activity mockActivity(String activity, String location, double cost) {
        return AIItineraryResponse.Activity.builder()
                .activity(activity)
                .location(location)
                .description(activity)
                .estimatedDurationHours(3.0)
                .estimatedCost(cost)
                .transportSuggestion("Local transport")
                .mealSuggestion("Local dining")
                .leisureSuggestion(null)
                .build();
    }

    private AIItineraryResponse.BudgetSummary mockBudgetSummary(double totalCost, int travelers) {
        return AIItineraryResponse.BudgetSummary.builder()
                .totalEstimatedCost(totalCost)
                .perPersonCost(totalCost / Math.max(1, travelers))
                .accommodationTotal(0.0)
                .transportTotal(0.0)
                .foodTotal(0.0)
                .activityTotal(totalCost)
                .miscellaneousTotal(0.0)
                .budgetStatus("within_budget")
                .budgetDifference(0.0)
                .build();
    }

    private AIConflictResponse generateMockConflicts(AIConflictRequest request) {
        List<AIConflictResponse.ConflictResolution> resolutions = request.getConflicts().stream()
                .map(conflict -> {
                    AIConflictResponse.AlternativeSolution alternative =
                            AIConflictResponse.AlternativeSolution.builder()
                                    .optionNumber(1)
                                    .title("Balanced group plan")
                                    .description("Combine shared priorities and leave optional choices flexible.")
                                    .advantages(List.of("Includes different group preferences"))
                                    .disadvantages(List.of("Requires some compromise"))
                                    .satisfiedPreferences(List.of())
                                    .tradeOffs(List.of("Optional choices may differ by traveler"))
                                    .affectedMembers(conflict.getMembers().stream()
                                            .map(AIConflictRequest.ConflictMember::getMemberId)
                                            .toList())
                                    .build();
                    return AIConflictResponse.ConflictResolution.builder()
                            .conflictId(conflict.getConflictId())
                            .category(conflict.getCategory())
                            .analysis("Review member preferences together before making final choices.")
                            .underlyingReason("Members may have different travel priorities.")
                            .alternatives(List.of(alternative))
                            .suggestedFairSolution(alternative.getDescription())
                            .reasoning("A flexible shared plan can accommodate varied priorities.")
                            .build();
                })
                .toList();
        return AIConflictResponse.builder()
                .requestId("mock")
                .tripId(request.getTripId())
                .resolutions(resolutions)
                .generalRecommendations(List.of("Discuss trade-offs and agree as a group."))
                .disclaimer("Development fallback; this is advisory only.")
                .generatedAt(java.time.Instant.now().toString())
                .build();
    }
}
