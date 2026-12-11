package com.studytracker.service;

import com.studytracker.dto.response.ReviewsDTO;
import com.studytracker.entity.Review;
import com.studytracker.entity.StudyLog;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.ReviewRepository;
import com.studytracker.repository.StudyLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Revisao espacada: depois de estudar um topico, lembra de revisar em 1, 7 e 30 dias. */
@Service
public class ReviewService {

    public static final List<Integer> INTERVALS = List.of(1, 7, 30);
    private static final int UPCOMING_LIMIT = 10;

    private final ReviewRepository reviews;
    private final StudyLogRepository studyLogs;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public ReviewService(ReviewRepository reviews, StudyLogRepository studyLogs,
                         CurrentUserProvider currentUser, Clock clock) {
        this.reviews = reviews;
        this.studyLogs = studyLogs;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReviewsDTO list() {
        Long userId = currentUser.getUserId();
        LocalDate today = LocalDate.now(clock);
        List<ReviewsDTO.Item> due = reviews
                .findByUserIdAndDoneAtIsNullAndDueDateLessThanEqualOrderByDueDateAscIdAsc(userId, today)
                .stream().map(ReviewService::toItem).toList();
        List<ReviewsDTO.Item> upcoming = reviews
                .findByUserIdAndDoneAtIsNullAndDueDateAfterOrderByDueDateAscIdAsc(userId, today)
                .stream().limit(UPCOMING_LIMIT).map(ReviewService::toItem).toList();
        return new ReviewsDTO(due, upcoming);
    }

    /** Agenda as revisoes de um registro do usuario (se ja tinha, nao duplica). */
    @Transactional
    public ReviewsDTO scheduleFor(Long studyLogId) {
        Long userId = currentUser.getUserId();
        StudyLog log = studyLogs.findById(studyLogId)
                .filter(l -> l.getGoal().getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Registro de estudo não encontrado"));
        if (!reviews.existsByStudyLogId(log.getId())) {
            for (int days : INTERVALS) {
                Review review = new Review();
                review.setUserId(userId);
                review.setStudyLogId(log.getId());
                review.setTopic(log.getTopic());
                review.setIntervalDays(days);
                review.setDueDate(log.getStudyDate().plusDays(days));
                reviews.save(review);
            }
            reviews.flush();
        }
        return list();
    }

    @Transactional
    public ReviewsDTO markDone(Long reviewId) {
        Review review = reviews.findByIdAndUserId(reviewId, currentUser.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Revisão não encontrada"));
        if (review.getDoneAt() == null) {
            review.setDoneAt(LocalDateTime.now(clock));
            reviews.saveAndFlush(review);
        }
        return list();
    }

    private static ReviewsDTO.Item toItem(Review r) {
        return new ReviewsDTO.Item(r.getId(), r.getStudyLogId(), r.getTopic(), r.getIntervalDays(), r.getDueDate());
    }
}
