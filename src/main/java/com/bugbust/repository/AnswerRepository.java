package com.bugbust.repository;

import com.bugbust.entity.Answer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findByQuestionIdOrderByCreatedAtDesc(Long questionId);
    List<Answer> findByAuthorIdOrderByCreatedAtDesc(Long authorId);
}