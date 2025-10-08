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
public class QuestionResponse {
    private Long id;
    private String title;
    private String description;
    private String codeSnippet;
    private UserSummaryDTO author;
    private Set<TagDTO> tags;
    private Integer totalVotes;
    private Integer answerCount;
    private Integer viewCount;
    private Boolean resolved;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}