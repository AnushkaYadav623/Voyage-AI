package com.tripsync.controller;

import com.tripsync.dto.request.CastVoteRequest;
import com.tripsync.dto.request.CreatePollRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.PollResponse;
import com.tripsync.service.PollService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/polls")
public class PollController {
    private final PollService pollService;

    public PollController(PollService pollService) {
        this.pollService = pollService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PollResponse>>> getPolls(@PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.success("Polls retrieved", pollService.getPolls(tripId)));
    }

    @GetMapping("/{pollId}")
    public ResponseEntity<ApiResponse<PollResponse>> getPoll(
            @PathVariable Long tripId, @PathVariable Long pollId) {
        return ResponseEntity.ok(ApiResponse.success("Poll retrieved", pollService.getPoll(tripId, pollId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PollResponse>> createPoll(
            @PathVariable Long tripId, @Valid @RequestBody CreatePollRequest request) {
        PollResponse poll = pollService.createPoll(tripId, request);
        return new ResponseEntity<>(ApiResponse.success("Poll created", poll), HttpStatus.CREATED);
    }

    @PostMapping("/{pollId}/votes")
    public ResponseEntity<ApiResponse<PollResponse>> castVote(
            @PathVariable Long tripId,
            @PathVariable Long pollId,
            @Valid @RequestBody CastVoteRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Vote recorded", pollService.castVote(tripId, pollId, request.getOptionId())));
    }

    @PatchMapping("/{pollId}/close")
    public ResponseEntity<ApiResponse<PollResponse>> closePoll(
            @PathVariable Long tripId, @PathVariable Long pollId) {
        return ResponseEntity.ok(ApiResponse.success("Poll closed", pollService.closePoll(tripId, pollId)));
    }
}
