package com.bugbust.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerResponse {
    private Long id;
    private String content;
    private String codeSnippet;
    private UserSummaryDTO author;
    private Integer totalVotes;
    private Boolean accepted;
    private String userVote; // "UP", "DOWN", or null
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}