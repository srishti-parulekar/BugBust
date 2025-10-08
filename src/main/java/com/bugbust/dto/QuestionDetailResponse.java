package com.bugbust.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionDetailResponse {
    private Long id;
    private String title;
    private String description;
    private String codeSnippet;
    private UserSummaryDTO author;
    private Set<TagDTO> tags;
    private List<AnswerResponse> answers;
    private Integer totalVotes;
    private Integer viewCount;
    private Boolean resolved;
    private String userVote; // "UP", "DOWN", or null
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}