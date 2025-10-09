package com.bugbust.service;

import com.bugbust.entity.*;
import com.bugbust.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VoteService {

    private final QuestionVoteRepository questionVoteRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;

    @Transactional
    public void voteQuestion(Long questionId, String voteType, User user) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        if (question.getAuthor().getId().equals(user.getId())) {
            throw new RuntimeException("You cannot vote on your own question");
        }

        QuestionVote existingVote = questionVoteRepository
                .findByQuestionIdAndUserId(questionId, user.getId())
                .orElse(null);

        if (existingVote != null) {
            if (existingVote.getVoteType().equals(voteType)) {
                // Remove vote if same type
                questionVoteRepository.delete(existingVote);
            } else {
                // Update vote type
                existingVote.setVoteType(voteType);
                questionVoteRepository.save(existingVote);
            }
        } else {
            // Create new vote
            QuestionVote vote = QuestionVote.builder()
                    .question(question)
                    .user(user)
                    .voteType(voteType)
                    .build();
            questionVoteRepository.save(vote);
        }
    }

    @Transactional
    public void voteAnswer(Long answerId, String voteType, User user) {
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new RuntimeException("Answer not found"));

        if (answer.getAuthor().getId().equals(user.getId())) {
            throw new RuntimeException("You cannot vote on your own answer");
        }

        AnswerVote existingVote = answerVoteRepository
                .findByAnswerIdAndUserId(answerId, user.getId())
                .orElse(null);

        if (existingVote != null) {
            if (existingVote.getVoteType().equals(voteType)) {
                // Remove vote if same type
                answerVoteRepository.delete(existingVote);
            } else {
                // Update vote type
                existingVote.setVoteType(voteType);
                answerVoteRepository.save(existingVote);
            }
        } else {
            // Create new vote
            AnswerVote vote = AnswerVote.builder()
                    .answer(answer)
                    .user(user)
                    .voteType(voteType)
                    .build();
            answerVoteRepository.save(vote);
        }
    }
}