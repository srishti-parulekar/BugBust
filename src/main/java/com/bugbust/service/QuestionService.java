package com.bugbust.service;

import com.bugbust.dto.*;
import com.bugbust.entity.Question;
import com.bugbust.entity.QuestionVote;
import com.bugbust.entity.Tag;
import com.bugbust.entity.User;
import com.bugbust.repository.QuestionRepository;
import com.bugbust.repository.QuestionVoteRepository;
import com.bugbust.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final TagRepository tagRepository;
    private final QuestionVoteRepository questionVoteRepository;
    private final UserService userService;

    @Transactional
    public QuestionResponse createQuestion(QuestionRequest request, User author) {
        Set<Tag> tags = new HashSet<>();

        if (request.getTags() != null) {
            for (String tagName : request.getTags()) {
                Tag tag = tagRepository.findByName(tagName)
                        .orElseGet(() -> {
                            Tag newTag = Tag.builder()
                                    .name(tagName)
                                    .useCount(0)
                                    .build();
                            return tagRepository.save(newTag);
                        });
                tag.setUseCount(tag.getUseCount() + 1);
                tags.add(tag);
            }
        }

        Question question = Question.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .codeSnippet(request.getCodeSnippet())
                .author(author)
                .tags(tags)
                .build();

        question = questionRepository.save(question);
        return mapToResponse(question);
    }

    @Transactional
    public QuestionDetailResponse getQuestionById(Long id, User currentUser) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        // Increment view count safely
        question.setViewCount(Optional.ofNullable(question.getViewCount()).orElse(0) + 1);
        questionRepository.save(question);

        return mapToDetailResponse(question, currentUser);
    }

    public Page<QuestionResponse> getAllQuestions(Pageable pageable) {
        return questionRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::mapToResponseSafe);
    }

    public Page<QuestionResponse> getQuestionsByTag(String tagName, Pageable pageable) {
        return questionRepository.findByTagName(tagName, pageable)
                .map(this::mapToResponseSafe);
    }

    public Page<QuestionResponse> searchQuestions(String keyword, Pageable pageable) {
        return questionRepository.searchQuestions(keyword, pageable)
                .map(this::mapToResponseSafe);
    }

    public Page<QuestionResponse> getQuestionsByUser(Long userId, Pageable pageable) {
        return questionRepository.findByAuthorIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::mapToResponseSafe);
    }

    @Transactional
    public QuestionResponse updateQuestion(Long id, QuestionRequest request, User author) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        if (!question.getAuthor().getId().equals(author.getId())) {
            throw new RuntimeException("You can only update your own questions");
        }

        question.setTitle(request.getTitle());
        question.setDescription(request.getDescription());
        question.setCodeSnippet(request.getCodeSnippet());

        question = questionRepository.save(question);
        return mapToResponse(question);
    }

    @Transactional
    public void deleteQuestion(Long id, User author) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        if (!question.getAuthor().getId().equals(author.getId())) {
            throw new RuntimeException("You can only delete your own questions");
        }

        questionRepository.delete(question);
    }

    @Transactional
    public void markAsResolved(Long id, User author) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        if (!question.getAuthor().getId().equals(author.getId())) {
            throw new RuntimeException("You can only mark your own questions as resolved");
        }

        question.setResolved(true);
        questionRepository.save(question);
    }

    /**
     * Safe mapper to avoid ConcurrentModificationException
     */
    private QuestionResponse mapToResponseSafe(Question question) {
        // Defensive copies for lazy collections
        Set<Tag> tagsCopy = new HashSet<>(Optional.ofNullable(question.getTags()).orElse(Collections.emptySet()));
        int answersCount = Optional.ofNullable(question.getAnswers()).map(Collection::size).orElse(0);

        return QuestionResponse.builder()
                .id(question.getId())
                .title(question.getTitle())
                .description(question.getDescription())
                .codeSnippet(question.getCodeSnippet())
                .author(userService.getUserSummary(question.getAuthor()))
                .tags(tagsCopy.stream().map(this::mapToTagDTO).collect(Collectors.toSet()))
                .totalVotes(question.getTotalVotes())
                .answerCount(answersCount)
                .viewCount(question.getViewCount())
                .resolved(question.getResolved())
                .createdAt(question.getCreatedAt())
                .updatedAt(question.getUpdatedAt())
                .build();
    }

    private QuestionResponse mapToResponse(Question question) {
        return mapToResponseSafe(question);
    }

    private QuestionDetailResponse mapToDetailResponse(Question question, User currentUser) {
        String userVote = null;
        if (currentUser != null) {
            userVote = questionVoteRepository
                    .findByQuestionIdAndUserId(question.getId(), currentUser.getId())
                    .map(QuestionVote::getVoteType)
                    .orElse(null);
        }

        Set<Tag> tagsCopy = new HashSet<>(Optional.ofNullable(question.getTags()).orElse(Collections.emptySet()));

        return QuestionDetailResponse.builder()
                .id(question.getId())
                .title(question.getTitle())
                .description(question.getDescription())
                .codeSnippet(question.getCodeSnippet())
                .author(userService.getUserSummary(question.getAuthor()))
                .tags(tagsCopy.stream().map(this::mapToTagDTO).collect(Collectors.toSet()))
                .answers(null) // set in controller
                .totalVotes(question.getTotalVotes())
                .viewCount(question.getViewCount())
                .resolved(question.getResolved())
                .userVote(userVote)
                .createdAt(question.getCreatedAt())
                .updatedAt(question.getUpdatedAt())
                .build();
    }

    private TagDTO mapToTagDTO(Tag tag) {
        return TagDTO.builder()
                .id(tag.getId())
                .name(tag.getName())
                .description(tag.getDescription())
                .useCount(tag.getUseCount())
                .build();
    }
}
