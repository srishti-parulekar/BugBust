package com.bugbust.controller;

import com.bugbust.dto.QuestionDetailResponse;
import com.bugbust.dto.QuestionRequest;
import com.bugbust.dto.QuestionResponse;
import com.bugbust.entity.User;
import com.bugbust.service.AnswerService;
import com.bugbust.service.QuestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;
    private final AnswerService answerService;

    @PostMapping
    public ResponseEntity<QuestionResponse> createQuestion(
            @Valid @RequestBody QuestionRequest request,
            @RequestAttribute("currentUser") User currentUser) {
        return ResponseEntity.ok(questionService.createQuestion(request, currentUser));
    }

    @GetMapping
    public ResponseEntity<Page<QuestionResponse>> getAllQuestions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(questionService.getAllQuestions(pageable));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<QuestionDetailResponse> getQuestionById(
            @PathVariable Long id,
            @RequestAttribute(value = "currentUser", required = false) User currentUser) {
        try {
            QuestionDetailResponse response = questionService.getQuestionById(id, currentUser);
            response.setAnswers(answerService.getAnswersByQuestion(id, currentUser));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            throw e;
        }
    }

    @GetMapping("/search")
    public ResponseEntity<Page<QuestionResponse>> searchQuestions(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(questionService.searchQuestions(keyword, pageable));
    }

    @GetMapping("/tag/{tagName}")
    public ResponseEntity<Page<QuestionResponse>> getQuestionsByTag(
            @PathVariable String tagName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(questionService.getQuestionsByTag(tagName, pageable));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Page<QuestionResponse>> getQuestionsByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(questionService.getQuestionsByUser(userId, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<QuestionResponse> updateQuestion(
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequest request,
            @RequestAttribute("currentUser") User currentUser) {
        return ResponseEntity.ok(questionService.updateQuestion(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable Long id,
            @RequestAttribute("currentUser") User currentUser) {
        questionService.deleteQuestion(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<Void> markAsResolved(
            @PathVariable Long id,
            @RequestAttribute("currentUser") User currentUser) {
        questionService.markAsResolved(id, currentUser);
        return ResponseEntity.ok().build();
    }
}