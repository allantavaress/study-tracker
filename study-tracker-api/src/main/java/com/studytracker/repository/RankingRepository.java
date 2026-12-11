package com.studytracker.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.studytracker.entity.User;

/**
 * Dados do ranking em DUAS consultas, qualquer que seja o numero de participantes: quem participa e os
 * minutos de cada um por dia. Somas por periodo, ofensivas, setas e hall da fama saem disso em memoria
 * (antes era uma consulta de historico por pessoa a cada abertura da pagina).
 */
public interface RankingRepository extends Repository<User, Long> {

    /** E-mail da conta de sistema criada pela migration V2; ela nao participa do ranking. */
    String SYSTEM_ACCOUNT_EMAIL = "estudante@studytracker.local";

    interface Participant {
        Long getUserId();

        String getName();
    }

    interface UserDay {
        Long getUserId();

        LocalDate getStudyDate();

        Long getMinutes();
    }

    @Query(value = """
            SELECT u.id AS userId, u.name AS name
            FROM users u
            WHERE u.email <> :excludedEmail AND u.in_ranking = TRUE
            """, nativeQuery = true)
    List<Participant> findParticipants(@Param("excludedEmail") String excludedEmail);

    /** Minutos de cada participante em cada dia em que estudou. */
    @Query(value = """
            SELECT g.user_id AS userId, l.study_date AS studyDate, SUM(l.duration_minutes) AS minutes
            FROM study_logs l
            JOIN goals g ON g.id = l.goal_id
            JOIN users u ON u.id = g.user_id
            WHERE u.email <> :excludedEmail AND u.in_ranking = TRUE
            GROUP BY g.user_id, l.study_date
            """, nativeQuery = true)
    List<UserDay> findDailyMinutes(@Param("excludedEmail") String excludedEmail);
}
