package com.studytracker.repository;

import com.studytracker.entity.Challenge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ChallengeRepository extends JpaRepository<Challenge, Long> {

    List<Challenge> findByWeekStartOrderByIdAsc(LocalDate weekStart);

    interface UserTotals {
        Long getUserId();

        Long getMinutes();

        Long getQuestions();
    }

    /** Minutos e questoes por pessoa num intervalo (para o progresso dos desafios). */
    @Query("""
            select l.goal.user.id as userId,
                   coalesce(sum(l.durationMinutes), 0) as minutes,
                   coalesce(sum(l.questionsDone), 0) as questions
            from StudyLog l
            where l.studyDate between :from and :to
            group by l.goal.user.id
            """)
    List<UserTotals> totalsBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
