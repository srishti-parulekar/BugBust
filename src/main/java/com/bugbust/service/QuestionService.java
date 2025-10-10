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
        // Build the question first
        Question question = Question.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .codeSnippet(request.getCodeSnippet())
                .author(author)
                .viewCount(0)
                .resolved(false)
                .build();

        // Handle tags if provided
        if (request.getTags() != null && !request.getTags().isEmpty()) {
            Set<Tag> tags = new HashSet<>();
            List<String> uniqueTagNames = new ArrayList<>(new HashSet<>(request.getTags()));

            for (String tagName : uniqueTagNames) {
                // Get or create tag - DO NOT access tag.getQuestions()
                Tag tag = tagRepository.findByName(tagName)
                        .orElseGet(() -> {
                            Tag newTag = Tag.builder()
                                    .name(tagName)
                                    .useCount(0)
                                    .build();
                            return tagRepository.save(newTag);
                        });

                // Increment use count
                tag.setUseCount(Optional.ofNullable(tag.getUseCount()).orElse(0) + 1);
                // Save the tag to persist the use count
                tag = tagRepository.save(tag);

                // Add to the tags set
                tags.add(tag);
            }

            // Set tags on the question (ONLY set on the owning side)
            question.setTags(tags);
        }

        // Save the question with cascade
        question = questionRepository.saveAndFlush(question);

        return mapToResponse(question);
    }


    @Transactional(readOnly = true)
    public QuestionDetailResponse getQuestionById(Long id, User currentUser) {
        Question question = questionRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        // Increment view count safely
        question.setViewCount(Optional.ofNullable(question.getViewCount()).orElse(0) + 1);
        questionRepository.save(question);

        return mapToDetailResponse(question, currentUser);
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> getAllQuestions(Pageable pageable) {
        return questionRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::mapToResponseSafe);
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> getQuestionsByTag(String tagName, Pageable pageable) {
        return questionRepository.findByTagName(tagName, pageable)
                .map(this::mapToResponseSafe);
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> searchQuestions(String keyword, Pageable pageable) {
        return questionRepository.searchQuestions(keyword, pageable)
                .map(this::mapToResponseSafe);
    }

    @Transactional(readOnly = true)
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

        // Update tags if provided
        if (request.getTags() != null) {
            // Decrement use count for old tags
            if (question.getTags() != null) {
                for (Tag oldTag : new ArrayList<>(question.getTags())) {
                    oldTag.setUseCount(Math.max(0, oldTag.getUseCount() - 1));
                    tagRepository.save(oldTag);
                }
            }

            // Clear old tags
            question.getTags().clear();

            // Add new tags
            Set<Tag> newTags = new HashSet<>();
            List<String> uniqueTagNames = new ArrayList<>(new HashSet<>(request.getTags()));

            for (String tagName : uniqueTagNames) {
                Tag tag = tagRepository.findByName(tagName)
                        .orElseGet(() -> {
                            Tag newTag = Tag.builder()
                                    .name(tagName)
                                    .useCount(0)
                                    .build();
                            return tagRepository.save(newTag);
                        });

                tag.setUseCount(tag.getUseCount() + 1);
                tag = tagRepository.save(tag);
                newTags.add(tag);
            }

            question.setTags(newTags);
        }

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

        // Decrement tag use counts before deletion
        if (question.getTags() != null) {
            for (Tag tag : new ArrayList<>(question.getTags())) {
                tag.setUseCount(Math.max(0, tag.getUseCount() - 1));
                tagRepository.save(tag);
            }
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
    private QuestionDetailResponse mapToDetailResponse(Question question, User currentUser) {
        String userVote = null;
        if (currentUser != null) {
            userVote = questionVoteRepository
                    .findByQuestionIdAndUserId(question.getId(), currentUser.getId())
                    .map(QuestionVote::getVoteType)
                    .orElse(null);
        }

        // Calculate votes safely without accessing the collection
        int totalVotes = 0;
        try {
            if (question.getVotes() != null) {
                totalVotes = question.getVotes().stream()
                        .mapToInt(vote -> "UP".equals(vote.getVoteType()) ? 1 : -1)
                        .sum();
            }
        } catch (Exception e) {
            totalVotes = 0;
        }

        // Safely copy tags - convert to list first to avoid ConcurrentModificationException
        Set<TagDTO> tagDTOs = new HashSet<>();

        try {
            if (question.getTags() != null) {
                // Create a snapshot of the collection to avoid concurrent modification
                List<Tag> tagsList = new ArrayList<>(question.getTags());
                tagDTOs = tagsList.stream()
                        .map(this::mapToTagDTO)
                        .collect(Collectors.toSet());
            }

        } catch (Exception e) {
            tagDTOs = new HashSet<>();
        }

        return QuestionDetailResponse.builder()
                .id(question.getId())
                .title(question.getTitle())
                .description(question.getDescription())
                .codeSnippet(question.getCodeSnippet())
                .author(userService.getUserSummary(question.getAuthor()))
                .tags(tagDTOs)
                .answers(null)
                .totalVotes(totalVotes)
                .viewCount(question.getViewCount())
                .resolved(question.getResolved())
                .userVote(userVote)
                .createdAt(question.getCreatedAt())
                .updatedAt(question.getUpdatedAt())
                .build();
    }

    private QuestionResponse mapToResponse(Question question) {
        return mapToResponseSafe(question);
    }


    private QuestionResponse mapToResponseSafe(Question question) {
        // Calculate answers count safely
        int answersCount = 0;
        try {
            if (question.getAnswers() != null) {
                answersCount = question.getAnswers().size();
            }
        } catch (Exception e) {
            answersCount = 0;
        }

        // Calculate votes safely
        int totalVotes = 0;
        try {
            if (question.getVotes() != null) {
                totalVotes = question.getVotes().stream()
                        .mapToInt(vote -> "UP".equals(vote.getVoteType()) ? 1 : -1)
                        .sum();
            }
        } catch (Exception e) {
            totalVotes = 0;
        }

        // Safely copy tags
        Set<TagDTO> tagDTOs = new HashSet<>();
        try {
            if (question.getTags() != null) {
                List<Tag> tagsList = new ArrayList<>(question.getTags());
                tagDTOs = tagsList.stream()
                        .map(this::mapToTagDTO)
                        .collect(Collectors.toSet());
            }
        } catch (Exception e) {
            tagDTOs = new HashSet<>();
        }

        return QuestionResponse.builder()
                .id(question.getId())
                .title(question.getTitle())
                .description(question.getDescription())
                .codeSnippet(question.getCodeSnippet())
                .author(userService.getUserSummary(question.getAuthor()))
                .tags(tagDTOs)
                .totalVotes(totalVotes)
                .answerCount(answersCount)
                .viewCount(question.getViewCount())
                .resolved(question.getResolved())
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