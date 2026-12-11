package com.studytracker.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.studytracker.entity.StudyLog;

public interface StudyLogRepository extends JpaRepository<StudyLog, Long>, JpaSpecificationExecutor<StudyLog> {

    /** Total de minutos estudados por dia (usado no calculo da ofensiva). */
    interface DailyMinutes {
        LocalDate getStudyDate();

        Long getMinutes();
    }

    // ---- Somas por meta (fonte unica de verdade para o progresso: regra 3) ----

    @Query("select coalesce(sum(l.durationMinutes), 0L) from StudyLog l where l.goal.id = :goalId")
    long sumMinutesByGoalId(@Param("goalId") Long goalId);

    @Query("select coalesce(sum(l.questionsDone), 0L) from StudyLog l where l.goal.id = :goalId")
    long sumQuestionsByGoalId(@Param("goalId") Long goalId);

    // ---- Somas por usuario ----

    @Query("select coalesce(sum(l.durationMinutes), 0L) from StudyLog l where l.goal.user.id = :userId")
    long sumMinutesByUserId(@Param("userId") Long userId);

    @Query("select coalesce(sum(l.questionsDone), 0L) from StudyLog l where l.goal.user.id = :userId")
    long sumQuestionsByUserId(@Param("userId") Long userId);

    @Query("""
            select coalesce(sum(l.durationMinutes), 0L) from StudyLog l
            where l.goal.user.id = :userId and l.studyDate between :start and :end
            """)
    long sumMinutesBetween(@Param("userId") Long userId,
                           @Param("start") LocalDate start,
                           @Param("end") LocalDate end);

    @Query("""
            select coalesce(sum(l.questionsDone), 0L) from StudyLog l
            where l.goal.user.id = :userId and l.studyDate between :start and :end
            """)
    long sumQuestionsBetween(@Param("userId") Long userId,
                             @Param("start") LocalDate start,
                             @Param("end") LocalDate end);

    long countByGoalUserId(Long userId);

    @Query("""
            select l.studyDate as studyDate, sum(l.durationMinutes) as minutes
            from StudyLog l
            where l.goal.user.id = :userId
            group by l.studyDate
            """)
    List<DailyMinutes> findDailyMinutes(@Param("userId") Long userId);

    /** Totais de um dia (mapa de calor). */
    interface DailyTotals {
        LocalDate getStudyDate();

        Long getMinutes();

        Long getQuestions();
    }

    @Query("""
            select l.studyDate as studyDate, sum(l.durationMinutes) as minutes, sum(l.questionsDone) as questions
            from StudyLog l
            where l.goal.user.id = :userId and l.studyDate between :start and :end
            group by l.studyDate
            """)
    List<DailyTotals> findDailyTotalsBetween(@Param("userId") Long userId,
                                             @Param("start") LocalDate start,
                                             @Param("end") LocalDate end);

    // ---- Listagens ----

    @EntityGraph(attributePaths = "goal")
    List<StudyLog> findByGoalUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = "goal")
    List<StudyLog> findByGoalUserIdOrderByStudyDateAscIdAsc(Long userId);

    @EntityGraph(attributePaths = "goal")
    List<StudyLog> findByGoalUserIdAndStudyDateBetween(Long userId, LocalDate start, LocalDate end);

    @Override
    @EntityGraph(attributePaths = "goal")
    Page<StudyLog> findAll(Specification<StudyLog> spec, Pageable pageable);
}
