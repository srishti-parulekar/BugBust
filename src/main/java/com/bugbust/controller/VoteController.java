package com.bugbust.controller;

import com.bugbust.dto.VoteRequest;
import com.bugbust.entity.User;
import com.bugbust.service.VoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/votes")
@RequiredArgsConstructor
public class VoteController {

    private final VoteService voteService;

    @PostMapping("/question/{questionId}")
    public ResponseEntity<Void> voteQuestion(
            @PathVariable Long questionId,
            @Valid @RequestBody VoteRequest request,
            @RequestAttribute("currentUser") User currentUser) {
        voteService.voteQuestion(questionId, request.getVoteType(), currentUser);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/answer/{answerId}")
    public ResponseEntity<Void> voteAnswer(
            @PathVariable Long answerId,
            @Valid @RequestBody VoteRequest request,
            @RequestAttribute("currentUser") User currentUser) {
        voteService.voteAnswer(answerId, request.getVoteType(), currentUser);
        return ResponseEntity.ok().build();
    }
}