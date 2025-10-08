package com.bugbust.repository;

import com.bugbust.entity.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {

    // Fetch with tags eagerly loaded to prevent lazy loading issues
    @Query("SELECT DISTINCT q FROM Question q " +
            "LEFT JOIN FETCH q.tags " +
            "LEFT JOIN FETCH q.author " +
            "ORDER BY q.createdAt DESC")
    Page<Question> findAllWithTagsAndAuthor(Pageable pageable);

    // Use this instead of findAllByOrderByCreatedAtDesc
    default Page<Question> findAllByOrderByCreatedAtDesc(Pageable pageable) {
        return findAllWithTagsAndAuthor(pageable);
    }

    @Query("SELECT DISTINCT q FROM Question q " +
            "LEFT JOIN FETCH q.tags t " +
            "LEFT JOIN FETCH q.author " +
            "WHERE t.name = :tagName " +
            "ORDER BY q.createdAt DESC")
    Page<Question> findByTagNameWithFetch(@Param("tagName") String tagName, Pageable pageable);

    // Use this instead of findByTagName
    default Page<Question> findByTagName(String tagName, Pageable pageable) {
        return findByTagNameWithFetch(tagName, pageable);
    }

    @Query("SELECT DISTINCT q FROM Question q " +
            "LEFT JOIN FETCH q.tags " +
            "LEFT JOIN FETCH q.author " +
            "WHERE LOWER(q.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(q.description) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "ORDER BY q.createdAt DESC")
    Page<Question> searchQuestionsWithFetch(@Param("keyword") String keyword, Pageable pageable);

    // Use this instead of searchQuestions
    default Page<Question> searchQuestions(String keyword, Pageable pageable) {
        return searchQuestionsWithFetch(keyword, pageable);
    }

    @Query("SELECT DISTINCT q FROM Question q " +
            "LEFT JOIN FETCH q.tags " +
            "LEFT JOIN FETCH q.author a " +
            "WHERE a.id = :userId " +
            "ORDER BY q.createdAt DESC")
    Page<Question> findByAuthorIdWithFetch(@Param("userId") Long userId, Pageable pageable);

    // Use this instead of findByAuthorIdOrderByCreatedAtDesc
    default Page<Question> findByAuthorIdOrderByCreatedAtDesc(Long userId, Pageable pageable) {
        return findByAuthorIdWithFetch(userId, pageable);
    }

    @Query("SELECT q FROM Question q " +
            "LEFT JOIN FETCH q.tags " +
            "LEFT JOIN FETCH q.author " +
            "LEFT JOIN FETCH q.answers " +
            "WHERE q.id = :id")
    Optional<Question> findByIdWithDetails(@Param("id") Long id);
}