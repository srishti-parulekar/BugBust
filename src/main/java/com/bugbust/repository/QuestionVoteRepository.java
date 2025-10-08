package com.bugbust.repository;

import com.bugbust.entity.QuestionVote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionVoteRepository extends JpaRepository<QuestionVote, Long> {
    Optional<QuestionVote> findByQuestionIdAndUserId(Long questionId, Long userId);
    void deleteByQuestionIdAndUserId(Long questionId, Long userId);
}