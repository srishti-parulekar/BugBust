package com.bugbust.service;

import com.bugbust.dto.AnswerRequest;
import com.bugbust.dto.AnswerResponse;
import com.bugbust.entity.Answer;
import com.bugbust.entity.AnswerVote;
import com.bugbust.entity.Question;
import com.bugbust.entity.User;
import com.bugbust.repository.AnswerRepository;
import com.bugbust.repository.AnswerVoteRepository;
import com.bugbust.repository.QuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnswerService {

    private final AnswerRepository answerRepository;
    private final QuestionRepository questionRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final UserService userService;

    @Transactional
    public AnswerResponse createAnswer(Long questionId, AnswerRequest request, User author) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        Answer answer = Answer.builder()
                .content(request.getContent())
                .codeSnippet(request.getCodeSnippet())
                .question(question)
                .author(author)
                .build();

        answer = answerRepository.save(answer);
        return mapToResponse(answer, null);
    }

    public List<AnswerResponse> getAnswersByQuestion(Long questionId, User currentUser) {
        return answerRepository.findByQuestionIdOrderByCreatedAtDesc(questionId)
                .stream()
                .map(answer -> mapToResponse(answer, currentUser))
                .collect(Collectors.toList());
    }

    public List<AnswerResponse> getAnswersByUser(Long userId) {
        return answerRepository.findByAuthorIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(answer -> mapToResponse(answer, null))
                .collect(Collectors.toList());
    }

    @Transactional
    public AnswerResponse updateAnswer(Long id, AnswerRequest request, User author) {
        Answer answer = answerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Answer not found"));

        if (!answer.getAuthor().getId().equals(author.getId())) {
            throw new RuntimeException("You can only update your own answers");
        }

        answer.setContent(request.getContent());
        answer.setCodeSnippet(request.getCodeSnippet());

        answer = answerRepository.save(answer);
        return mapToResponse(answer, author);
    }

    @Transactional
    public void deleteAnswer(Long id, User author) {
        Answer answer = answerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Answer not found"));

        if (!answer.getAuthor().getId().equals(author.getId())) {
            throw new RuntimeException("You can only delete your own answers");
        }

        answerRepository.delete(answer);
    }

    @Transactional
    public void acceptAnswer(Long answerId, User questionAuthor) {
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new RuntimeException("Answer not found"));

        Question question = answer.getQuestion();

        if (!question.getAuthor().getId().equals(questionAuthor.getId())) {
            throw new RuntimeException("Only question author can accept answers");
        }

        // Unaccept all other answers
        question.getAnswers().forEach(a -> a.setAccepted(false));

        // Accept this answer
        answer.setAccepted(true);
        answerRepository.save(answer);

        // Mark question as resolved
        question.setResolved(true);
        questionRepository.save(question);
    }

    private AnswerResponse mapToResponse(Answer answer, User currentUser) {
        String userVote = null;
        if (currentUser != null) {
            userVote = answerVoteRepository
                    .findByAnswerIdAndUserId(answer.getId(), currentUser.getId())
                    .map(AnswerVote::getVoteType)
                    .orElse(null);
        }

        return AnswerResponse.builder()
                .id(answer.getId())
                .content(answer.getContent())
                .codeSnippet(answer.getCodeSnippet())
                .author(userService.getUserSummary(answer.getAuthor()))
                .totalVotes(answer.getTotalVotes())
                .accepted(answer.getAccepted())
                .userVote(userVote)
                .createdAt(answer.getCreatedAt())
                .updatedAt(answer.getUpdatedAt())
                .build();
    }
}