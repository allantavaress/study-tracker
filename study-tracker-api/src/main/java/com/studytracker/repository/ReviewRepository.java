package com.studytracker.repository;

import com.studytracker.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByUserIdAndDoneAtIsNullAndDueDateLessThanEqualOrderByDueDateAscIdAsc(Long userId, LocalDate date);

    List<Review> findByUserIdAndDoneAtIsNullAndDueDateAfterOrderByDueDateAscIdAsc(Long userId, LocalDate date);

    boolean existsByStudyLogId(Long studyLogId);

    Optional<Review> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndDoneAtIsNullAndDueDateLessThanEqual(Long userId, LocalDate date);
}
