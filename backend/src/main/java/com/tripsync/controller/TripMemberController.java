package com.tripsync.controller;

import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.TripMemberResponse;
import com.tripsync.service.TripMemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Trip Member Controller — member management and invitation endpoints.
 *
 * ENDPOINTS:
 *   POST   /api/trips/{tripId}/invite                → Generate invitation (admin only)
 *   GET    /api/trips/{tripId}/members                → List all members
 *   DELETE /api/trips/{tripId}/members/{userId}       → Remove a member (admin only)
 */
@RestController
@RequestMapping("/api/trips/{tripId}")
public class TripMemberController {

    private final TripMemberService tripMemberService;

    public TripMemberController(TripMemberService tripMemberService) {
        this.tripMemberService = tripMemberService;
    }

    @PostMapping("/invite")
    public ResponseEntity<ApiResponse<Map<String, String>>> generateInvitation(@PathVariable Long tripId) {
        String invitationCode = tripMemberService.generateInvitation(tripId);
        Map<String, String> data = Map.of("invitationCode", invitationCode);
        return ResponseEntity.ok(ApiResponse.success("Invitation generated", data));
    }

    @GetMapping("/members")
    public ResponseEntity<ApiResponse<List<TripMemberResponse>>> getMembers(@PathVariable Long tripId) {
        List<TripMemberResponse> members = tripMemberService.getMembers(tripId);
        return ResponseEntity.ok(ApiResponse.success("Members retrieved", members));
    }

    @DeleteMapping("/members/{userId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable Long tripId, @PathVariable Long userId) {
        tripMemberService.removeMember(tripId, userId);
        return ResponseEntity.ok(ApiResponse.success("Member removed successfully"));
    }
}
