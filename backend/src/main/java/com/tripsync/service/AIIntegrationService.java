package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.request.AIItineraryModificationRequest;
import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.AIItineraryModificationResponse;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.dto.response.AIRecommendationResponse;
import com.tripsync.exception.AIServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class AIIntegrationService {
    private static final Logger logger = LoggerFactory.getLogger(AIIntegrationService.class);
    private static final String INTERNAL_API_KEY_HEADER = "X-Internal-API-Key";
    private static final String DISCLAIMER =
            "AI-generated estimates and recommendations are advisory and require group review.";

    private final RestTemplate restTemplate;

    @Value("${ai.service.url:http://localhost:8000}")
    private String aiServiceUrl;

    @Value("${ai.service.internal-api-key:}")
    private String internalApiKey;

    @Value("${ai.service.dev-mock-fallback-enabled:false}")
    private boolean devMockFallbackEnabled;

    public AIIntegrationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public AIRecommendationResponse getRecommendations(AIRecommendationRequest request) {
        return postWithFallback(
                "/ai/recommend-destinations",
                request,
                AIRecommendationResponse.class,
                () -> generateMockRecommendations(request));
    }

    public AIItineraryResponse generateItinerary(AIItineraryRequest request) {
        return postWithFallback(
                "/ai/generate-itinerary",
                request,
                AIItineraryResponse.class,
                () -> generateMockItinerary(request));
    }

    public AIConflictResponse analyzeConflicts(AIConflictRequest request) {
        return postWithFallback(
                "/ai/resolve-conflicts",
                request,
                AIConflictResponse.class,
                () -> generateMockConflicts(request));
    }

    public AIItineraryModificationResponse modifyItinerary(AIItineraryModificationRequest request) {
        return postWithFallback(
                "/ai/modify-itinerary",
                request,
                AIItineraryModificationResponse.class,
                () -> generateMockModification(request));
    }

    private <T> T postWithFallback(String path, Object request, Class<T> responseType, Supplier<T> fallback) {
        if (internalApiKey == null || internalApiKey.isBlank()) {
            if (devMockFallbackEnabled) {
                logger.warn("AI internal API key is missing; using explicitly enabled development mock");
                return fallback.get();
            }
            throw new AIServiceException("AI_INTERNAL_API_KEY is not configured");
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set(INTERNAL_API_KEY_HEADER, internalApiKey);

            String url = aiServiceUrl + path;
            ResponseEntity<T> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    new HttpEntity<>(request, headers),
                    responseType);
            if (response.getBody() == null) {
                throw new AIServiceException("AI service returned an empty response for " + path);
            }
            return response.getBody();
        } catch (HttpStatusCodeException e) {
            String responseBody = e.getResponseBodyAsString();
            if (responseBody.length() > 500) {
                responseBody = responseBody.substring(0, 500);
            }
            throw new AIServiceException(
                    "AI service returned HTTP " + e.getStatusCode().value() + " for " + path
                            + (responseBody.isBlank() ? "" : ": " + responseBody),
                    e);
        } catch (ResourceAccessException e) {
            if (devMockFallbackEnabled) {
                logger.warn("AI service unavailable for {}; using explicitly enabled development mock", path);
                return fallback.get();
            }
            throw new AIServiceException("AI service is unavailable at " + aiServiceUrl + path, e);
        } catch (RestClientException e) {
            throw new AIServiceException("AI service communication failed for " + path + ": " + e.getMessage(), e);
        }
    }

    private AIRecommendationResponse generateMockRecommendations(AIRecommendationRequest request) {
        List<AIRecommendationResponse.DestinationRecommendation> recommendations = List.of(
                AIRecommendationResponse.DestinationRecommendation.builder()
                        .name("Goa")
                        .country("India")
                        .description("A coastal destination with beaches and Portuguese heritage.")
                        .suitabilityScore(0.82)
                        .suitabilityLabel("Suitable")
                        .estimatedTotalCost(new BigDecimal("50000"))
                        .estimatedPerPersonCost(new BigDecimal("25000"))
                        .budgetCompatibility("Within the requested budget")
                        .preferenceMatchDetails(List.of("Coastal environment", "Local cuisine"))
                        .mainAttractions(List.of("Old Goa", "Dudhsagar Falls"))
                        .advantages(List.of("Varied activities"))
                        .disadvantages(List.of())
                        .reasons(List.of("Example development recommendation"))
                        .assumptions(List.of("Prices are illustrative"))
                        .build());
        return AIRecommendationResponse.builder()
                .requestId(UUID.randomUUID().toString())
                .tripId(request.getTripId())
                .recommendations(recommendations)
                .groupSize(request.getGroupSize())
                .currency(request.getCurrency())
                .disclaimer(DISCLAIMER)
                .generatedAt(Instant.now().toString())
                .build();
    }

    private AIItineraryResponse generateMockItinerary(AIItineraryRequest request) {
        int durationDays = request.getDurationDays() == null ? 3 : request.getDurationDays();
        int travelers = request.getNumTravelers() == null ? 1 : request.getNumTravelers();
        String destination = request.getDestination() == null ? "Example destination" : request.getDestination();
        LocalDate startDate = request.getStartDate() == null ? LocalDate.now() : request.getStartDate();
        BigDecimal totalCost = BigDecimal.valueOf(durationDays * 3000L);

        return AIItineraryResponse.builder()
                .requestId(UUID.randomUUID().toString())
                .tripId(request.getTripId())
                .destination(destination)
                .country(request.getCountry() == null ? "Not specified" : request.getCountry())
                .durationDays(durationDays)
                .days(generateMockDays(destination, startDate, durationDays))
                .accommodationSuggestions(List.of(
                        AIItineraryResponse.AccommodationSuggestion.builder()
                                .type("Example lodging")
                                .description("Illustrative development-only lodging suggestion")
                                .estimatedNightlyCost(new BigDecimal("1500"))
                                .notes("Verify availability before booking")
                                .build()))
                .budgetSummary(buildMockBudgetSummary(totalCost, travelers, request.getMaxBudget()))
                .planningNotes(List.of("This is development mock data, not an AI-generated itinerary."))
                .assumptions(List.of("Prices are illustrative"))
                .disclaimer(DISCLAIMER)
                .generatedAt(Instant.now().toString())
                .build();
    }

    private AIItineraryModificationResponse generateMockModification(AIItineraryModificationRequest request) {
        int travelers = request.getNumTravelers() == null ? 1 : request.getNumTravelers();
        BigDecimal totalCost = BigDecimal.valueOf(request.getDurationDays() * 3000L);
        return AIItineraryModificationResponse.builder()
                .requestId(UUID.randomUUID().toString())
                .tripId(request.getTripId())
                .modifiedItinerary(generateMockDays(request.getDestination(), request.getStartDate(),
                        request.getDurationDays()))
                .changesMade(List.of())
                .budgetSummary(buildMockBudgetSummary(totalCost, travelers, request.getBudgetMax()))
                .newConflicts(List.of())
                .preservedLockedActivities(request.getLockedActivityIds())
                .disclaimer(DISCLAIMER)
                .assumptions(List.of("Prices are illustrative"))
                .generatedAt(Instant.now().toString())
                .build();
    }

    private AIConflictResponse generateMockConflicts(AIConflictRequest request) {
        List<AIConflictResponse.ConflictResolution> resolutions = request.getConflicts().stream()
                .map(conflict -> {
                    List<String> members = conflict.getMembers().stream()
                            .map(AIConflictRequest.Member::getMemberId)
                            .collect(Collectors.toList());
                    AIConflictResponse.AlternativeSolution alternative =
                            AIConflictResponse.AlternativeSolution.builder()
                                    .optionNumber(1)
                                    .title("Discuss a middle ground")
                                    .description("Compare the stated preferences and agree on a shared option.")
                                    .advantages(List.of("Acknowledges both preferences"))
                                    .disadvantages(List.of("Requires group discussion"))
                                    .satisfiedPreferences(conflict.getMembers().stream()
                                            .map(AIConflictRequest.Member::getPreference)
                                            .collect(Collectors.toList()))
                                    .tradeOffs(List.of("Each member may need to compromise"))
                                    .affectedMembers(members)
                                    .build();
                    return AIConflictResponse.ConflictResolution.builder()
                            .conflictId(conflict.getConflictId())
                            .category(conflict.getCategory())
                            .analysis(conflict.getDescription())
                            .underlyingReason("Different member preferences")
                            .alternatives(List.of(alternative))
                            .suggestedFairSolution(alternative.getDescription())
                            .reasoning("Mock development response; not an AI analysis.")
                            .build();
                })
                .collect(Collectors.toList());
        return AIConflictResponse.builder()
                .requestId(UUID.randomUUID().toString())
                .tripId(request.getTripId())
                .resolutions(resolutions)
                .generalRecommendations(List.of("Discuss alternatives as a group."))
                .disclaimer("Development mock only. Conflicts are not automatically resolved.")
                .generatedAt(Instant.now().toString())
                .build();
    }

    private List<AIItineraryResponse.ItineraryDay> generateMockDays(
            String destination, LocalDate startDate, int durationDays) {
        List<AIItineraryResponse.ItineraryDay> days = new ArrayList<>();
        for (int day = 1; day <= durationDays; day++) {
            BigDecimal dailyCost = new BigDecimal("3000");
            days.add(AIItineraryResponse.ItineraryDay.builder()
                    .dayNumber(day)
                    .date(startDate.plusDays(day - 1L).toString())
                    .morning(mockActivity(destination, "Morning activity", "Breakfast and a local walk", "500"))
                    .afternoon(mockActivity(destination, "Afternoon activity", "Visit a local attraction", "1000"))
                    .evening(mockActivity(destination, "Evening activity", "Dinner and evening leisure", "1500"))
                    .dailyEstimatedCost(dailyCost)
                    .notes("Development mock schedule")
                    .build());
        }
        return days;
    }

    private AIItineraryResponse.TimeSlotActivity mockActivity(
            String destination, String activity, String description, String cost) {
        return AIItineraryResponse.TimeSlotActivity.builder()
                .activity(activity)
                .location(destination)
                .description(description)
                .estimatedDurationHours(3.0)
                .estimatedCost(new BigDecimal(cost))
                .transportSuggestion("Verify local transport options")
                .mealSuggestion(null)
                .leisureSuggestion(null)
                .build();
    }

    private AIItineraryResponse.BudgetSummary buildMockBudgetSummary(
            BigDecimal totalCost, int travelers, BigDecimal maxBudget) {
        BigDecimal zero = BigDecimal.ZERO;
        BigDecimal budgetDifference = maxBudget == null ? zero : maxBudget.subtract(totalCost);
        return AIItineraryResponse.BudgetSummary.builder()
                .totalEstimatedCost(totalCost)
                .perPersonCost(totalCost.divide(BigDecimal.valueOf(travelers), 2, java.math.RoundingMode.HALF_UP))
                .accommodationTotal(zero)
                .transportTotal(zero)
                .foodTotal(zero)
                .activityTotal(totalCost)
                .miscellaneousTotal(zero)
                .budgetStatus(maxBudget == null || totalCost.compareTo(maxBudget) <= 0
                        ? "within_budget" : "over_budget")
                .budgetDifference(budgetDifference)
                .build();
    }
}
