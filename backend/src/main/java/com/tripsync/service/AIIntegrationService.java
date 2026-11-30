package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.request.ItineraryModifyRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.dto.response.AIRecommendationResponse;
import com.tripsync.exception.AIServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Integration Service — HTTP client for the Python FastAPI AI microservice.
 *
 * FALLBACK BEHAVIOR:
 * When the AI service is offline (common during development), this service
 * returns mock data so the backend remains testable without the AI service running.
 */
@Service
public class AIIntegrationService {

    private static final Logger logger = LoggerFactory.getLogger(AIIntegrationService.class);

    private final RestTemplate restTemplate;

    @Value("${ai.service.url:http://localhost:8000}")
    private String aiServiceUrl;

    public AIIntegrationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Request destination recommendations from the AI service.
     */
    public AIRecommendationResponse getRecommendations(AIRecommendationRequest request) {
        try {
            logger.info("Requesting AI recommendations for trip {}", request.getTripId());
            String url = aiServiceUrl + "/api/ai/recommendations";
            AIRecommendationResponse response = restTemplate.postForObject(url, request, AIRecommendationResponse.class);
            if (response != null) {
                logger.info("Received {} recommendations from AI service",
                        response.getRecommendations() != null ? response.getRecommendations().size() : 0);
                return response;
            }
            throw new AIServiceException("AI service returned null response");
        } catch (RestClientException e) {
            logger.warn("AI service unreachable for recommendations, using mock data: {}", e.getMessage());
            return generateMockRecommendations(request);
        }
    }

    /**
     * Request itinerary generation from the AI service.
     */
    public AIItineraryResponse generateItinerary(AIItineraryRequest request) {
        try {
            logger.info("Requesting AI itinerary for trip {}", request.getTripId());
            String url = aiServiceUrl + "/api/ai/itinerary";
            AIItineraryResponse response = restTemplate.postForObject(url, request, AIItineraryResponse.class);
            if (response != null) {
                return response;
            }
            throw new AIServiceException("AI service returned null itinerary");
        } catch (RestClientException e) {
            logger.warn("AI service unreachable for itinerary, using mock data: {}", e.getMessage());
            return generateMockItinerary(request);
        }
    }

    /**
     * Request conflict analysis from the AI service.
     */
    public AIConflictResponse analyzeConflicts(AIConflictRequest request) {
        try {
            logger.info("Requesting AI conflict analysis for trip {}", request.getTripId());
            String url = aiServiceUrl + "/api/ai/conflicts";
            AIConflictResponse response = restTemplate.postForObject(url, request, AIConflictResponse.class);
            if (response != null) {
                return response;
            }
            throw new AIServiceException("AI service returned null conflict analysis");
        } catch (RestClientException e) {
            logger.warn("AI service unreachable for conflicts, using mock data: {}", e.getMessage());
            return generateMockConflicts();
        }
    }

    /**
     * Request itinerary modification from the AI service.
     */
    public AIItineraryResponse modifyItinerary(AIItineraryRequest baseRequest, ItineraryModifyRequest modifications) {
        try {
            logger.info("Requesting AI itinerary modification for trip {}", baseRequest.getTripId());
            String url = aiServiceUrl + "/api/ai/itinerary/modify";

            Map<String, Object> combinedRequest = new HashMap<>();
            combinedRequest.put("baseItinerary", baseRequest);
            combinedRequest.put("modifications", modifications);

            AIItineraryResponse response = restTemplate.postForObject(url, combinedRequest, AIItineraryResponse.class);
            if (response != null) {
                return response;
            }
            throw new AIServiceException("AI service returned null for modification");
        } catch (RestClientException e) {
            logger.warn("AI service unreachable for modification, using mock data: {}", e.getMessage());
            return generateMockItinerary(baseRequest);
        }
    }

    // ==================== Mock Data Generators (Development Fallback) ====================

    private AIRecommendationResponse generateMockRecommendations(AIRecommendationRequest request) {
        logger.info("Generating mock recommendations for development");

        AIRecommendationResponse.RecommendedDestination rec1 = AIRecommendationResponse.RecommendedDestination.builder()
                .name("Goa, India")
                .country("India")
                .description("Beautiful coastal state with stunning beaches, vibrant nightlife, and Portuguese heritage architecture.")
                .estimatedCostPerPerson(new BigDecimal("25000"))
                .budgetCompatibility("HIGH")
                .interestCompatibility("HIGH")
                .accommodationSuggestions("Beach resorts in North Goa, boutique hotels in South Goa")
                .attractionSuggestions("Baga Beach, Fort Aguada, Dudhsagar Falls, Old Goa Churches")
                .foodSuggestions("Seafood at beach shacks, Goan fish curry, Portuguese-influenced cuisine")
                .transportationSuggestions("Rent scooters for local travel, taxi for longer distances")
                .recommendationReason("Matches group interests in beaches and nightlife with moderate budget requirements")
                .aiConfidenceScore(0.92)
                .build();

        AIRecommendationResponse.RecommendedDestination rec2 = AIRecommendationResponse.RecommendedDestination.builder()
                .name("Manali, India")
                .country("India")
                .description("Popular hill station in Himachal Pradesh known for adventure sports and scenic mountain views.")
                .estimatedCostPerPerson(new BigDecimal("20000"))
                .budgetCompatibility("HIGH")
                .interestCompatibility("MEDIUM")
                .accommodationSuggestions("Cozy mountain lodges, riverside camps")
                .attractionSuggestions("Solang Valley, Rohtang Pass, Hadimba Temple, Old Manali")
                .foodSuggestions("Himachali cuisine, momos, Tibetan food in Old Manali cafes")
                .transportationSuggestions("Local bus or taxi from Delhi, rent bikes locally")
                .recommendationReason("Budget-friendly alternative with adventure activities")
                .aiConfidenceScore(0.78)
                .build();

        AIRecommendationResponse.RecommendedDestination rec3 = AIRecommendationResponse.RecommendedDestination.builder()
                .name("Jaipur, India")
                .country("India")
                .description("The Pink City, famous for majestic forts, palaces, and rich Rajasthani culture.")
                .estimatedCostPerPerson(new BigDecimal("18000"))
                .budgetCompatibility("HIGH")
                .interestCompatibility("MEDIUM")
                .accommodationSuggestions("Heritage havelis, budget hotels near Hawa Mahal")
                .attractionSuggestions("Amber Fort, Hawa Mahal, City Palace, Nahargarh Fort")
                .foodSuggestions("Dal Baati Churma, Laal Maas, street food at Johari Bazaar")
                .transportationSuggestions("Auto-rickshaws, Uber, local buses")
                .recommendationReason("Rich cultural experience within budget, great for sightseeing enthusiasts")
                .aiConfidenceScore(0.73)
                .build();

        return AIRecommendationResponse.builder()
                .recommendations(List.of(rec1, rec2, rec3))
                .build();
    }

    private AIItineraryResponse generateMockItinerary(AIItineraryRequest request) {
        logger.info("Generating mock itinerary for development");

        String dest = request.getDestination() != null ? request.getDestination() : "Goa, India";
        int days = request.getTotalDays() != null ? request.getTotalDays() : 3;

        List<AIItineraryResponse.DayPlan> dayPlans = new ArrayList<>();
        for (int i = 1; i <= days; i++) {
            AIItineraryResponse.Activity morning = AIItineraryResponse.Activity.builder()
                    .timeSlot("MORNING")
                    .title("Morning activity - Day " + i)
                    .description("Explore local attractions and enjoy breakfast at a popular spot")
                    .location(dest)
                    .estimatedCost(new BigDecimal("500"))
                    .startTime("08:00")
                    .endTime("12:00")
                    .foodSuggestion("Local breakfast specialties")
                    .transportSuggestion("Walking or auto-rickshaw")
                    .build();

            AIItineraryResponse.Activity afternoon = AIItineraryResponse.Activity.builder()
                    .timeSlot("AFTERNOON")
                    .title("Afternoon activity - Day " + i)
                    .description("Visit popular landmarks and have lunch at recommended restaurants")
                    .location(dest)
                    .estimatedCost(new BigDecimal("1000"))
                    .startTime("12:00")
                    .endTime("17:00")
                    .foodSuggestion("Local lunch specialties")
                    .transportSuggestion("Taxi or rented vehicle")
                    .build();

            AIItineraryResponse.Activity evening = AIItineraryResponse.Activity.builder()
                    .timeSlot("EVENING")
                    .title("Evening activity - Day " + i)
                    .description("Enjoy dinner and evening entertainment")
                    .location(dest)
                    .estimatedCost(new BigDecimal("1500"))
                    .startTime("17:00")
                    .endTime("22:00")
                    .foodSuggestion("Dinner at top-rated restaurant")
                    .transportSuggestion("Taxi back to accommodation")
                    .build();

            dayPlans.add(AIItineraryResponse.DayPlan.builder()
                    .dayNumber(i)
                    .date(request.getStartDate() != null ? request.getStartDate() : "2026-12-" + (15 + i - 1))
                    .activities(List.of(morning, afternoon, evening))
                    .build());
        }

        return AIItineraryResponse.builder()
                .destination(dest)
                .totalDays(days)
                .totalEstimatedCost(new BigDecimal(days * 3000))
                .dayPlans(dayPlans)
                .build();
    }

    private AIConflictResponse generateMockConflicts() {
        logger.info("Generating mock conflict analysis for development");

        AIConflictResponse.DetectedConflict conflict1 = AIConflictResponse.DetectedConflict.builder()
                .type("BUDGET")
                .description("Significant budget range difference between group members")
                .severity("MEDIUM")
                .involvedMembers(List.of("Member 1", "Member 2"))
                .build();

        AIConflictResponse.SuggestedCompromise compromise1 = AIConflictResponse.SuggestedCompromise.builder()
                .conflictType("BUDGET")
                .suggestion("Consider a mid-range budget of INR 22,000 per person with mix of budget and premium activities")
                .reasoning("Balances the high-budget member preferences with budget-conscious members")
                .alternativeOption("Split some activities: budget members can skip premium experiences")
                .build();

        return AIConflictResponse.builder()
                .conflicts(List.of(conflict1))
                .compromises(List.of(compromise1))
                .build();
    }
}
