package com.tripsync.config;

import com.tripsync.repository.TripMemberRepository;
import com.tripsync.security.JwtTokenProvider;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.security.Principal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TripWebSocketAuthInterceptor implements ChannelInterceptor {

    private static final Pattern TRIP_TOPIC =
            Pattern.compile("^/topic/trip/(\\d+)/(chat|events)$");

    private final JwtTokenProvider jwtTokenProvider;
    private final TripMemberRepository tripMemberRepository;

    public TripWebSocketAuthInterceptor(JwtTokenProvider jwtTokenProvider,
                                        TripMemberRepository tripMemberRepository) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tripMemberRepository = tripMemberRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) return message;

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            return authenticateConnection(accessor) ? message : null;
        }
        if (StompCommand.SEND.equals(accessor.getCommand())) {
            return null;
        }
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            return authorizeSubscription(accessor) ? message : null;
        }
        return message;
    }

    private boolean authenticateConnection(StompHeaderAccessor accessor) {
        String authorization = accessor.getFirstNativeHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) return false;

        String token = authorization.substring("Bearer ".length()).trim();
        if (token.isEmpty() || !jwtTokenProvider.validateToken(token)) return false;

        Long userId = jwtTokenProvider.getUserIdFromToken(token);
        accessor.setUser(new UsernamePasswordAuthenticationToken(userId, null, List.of()));
        return true;
    }

    private boolean authorizeSubscription(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (!(principal instanceof UsernamePasswordAuthenticationToken authentication)
                || !(authentication.getPrincipal() instanceof Long userId)) {
            return false;
        }
        String destination = accessor.getDestination();
        if (destination == null) return false;

        Matcher matcher = TRIP_TOPIC.matcher(destination);
        if (!matcher.matches()) return false;
        try {
            Long tripId = Long.parseLong(matcher.group(1));
            return tripMemberRepository.existsByTripIdAndUserId(tripId, userId);
        } catch (NumberFormatException exception) {
            return false;
        }
    }
}
