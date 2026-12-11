package com.studytracker.repository;

import com.studytracker.entity.Reaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReactionRepository extends JpaRepository<Reaction, Long> {

    List<Reaction> findByReactionDateBetween(LocalDate from, LocalDate to);

    Optional<Reaction> findByFromUserIdAndToUserIdAndEmojiAndReactionDate(Long fromUserId, Long toUserId,
                                                                           String emoji, LocalDate reactionDate);

    long countByToUserId(Long toUserId);
}
