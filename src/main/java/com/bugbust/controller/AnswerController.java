package com.bugbust.controller;

import com.bugbust.dto.AnswerRequest;
import com.bugbust.dto.AnswerResponse;
import com.bugbust.entity.User;
import com.bugbust.service.AnswerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/answers")
@RequiredArgsConstructor
public class AnswerController {

    private final AnswerService answerService;

    @PostMapping("/question/{questionId}")
    public ResponseEntity<AnswerResponse> createAnswer(
            @PathVariable Long questionId,
            @Valid @RequestBody AnswerRequest request,
            @RequestAttribute("currentUser") User currentUser) {
        return ResponseEntity.ok(answerService.createAnswer(questionId, request, currentUser));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<AnswerResponse>> getAnswersByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(answerService.getAnswersByUser(userId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AnswerResponse> updateAnswer(
            @PathVariable Long id,
            @Valid @RequestBody AnswerRequest request,
            @RequestAttribute("currentUser") User currentUser) {
        return ResponseEntity.ok(answerService.updateAnswer(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAnswer(
            @PathVariable Long id,
            @RequestAttribute("currentUser") User currentUser) {
        answerService.deleteAnswer(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<Void> acceptAnswer(
            @PathVariable Long id,
            @RequestAttribute("currentUser") User currentUser) {
        answerService.acceptAnswer(id, currentUser);
        return ResponseEntity.ok().build();
    }
}