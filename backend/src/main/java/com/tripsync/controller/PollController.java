package com.tripsync.controller;

import com.tripsync.dto.request.CreatePollRequest;
import com.tripsync.dto.request.PollVoteRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.PollResponse;
import com.tripsync.service.PollService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PollController {

    private final PollService pollService;

    public PollController(PollService pollService) {
        this.pollService = pollService;
    }

    @GetMapping("/trips/{tripId}/polls")
    public ResponseEntity<ApiResponse<List<PollResponse>>> getPolls(@PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Trip polls retrieved", pollService.getPolls(tripId)));
    }

    @PostMapping("/trips/{tripId}/polls")
    public ResponseEntity<ApiResponse<PollResponse>> createPoll(
            @PathVariable Long tripId,
            @Valid @RequestBody CreatePollRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Poll created successfully", pollService.createPoll(tripId, request)));
    }

    @PostMapping("/polls/{pollId}/votes")
    public ResponseEntity<ApiResponse<PollResponse>> vote(
            @PathVariable Long pollId,
            @Valid @RequestBody PollVoteRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Vote saved successfully", pollService.vote(pollId, request)));
    }

    @PostMapping("/polls/{pollId}/close")
    public ResponseEntity<ApiResponse<PollResponse>> closePoll(@PathVariable Long pollId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Poll closed successfully", pollService.closePoll(pollId)));
    }
}
