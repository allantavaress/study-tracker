package com.studytracker.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.studytracker.entity.User;

/** Consulta agregada do ranking: a soma e feita no banco, nunca em memoria. */
public interface RankingRepository extends Repository<User, Long> {

    /** E-mail da conta de sistema criada pela migration V2; ela nao participa do ranking. */
    String SYSTEM_ACCOUNT_EMAIL = "estudante@studytracker.local";

    interface UserMinutes {
        Long getUserId();

        String getName();

        Long getMinutes();
    }

    /**
     * Minutos de cada usuario no intervalo inclusivo [from, to]. A condicao de data fica no ON
     * de proposito: quem nao estudou no periodo continua no resultado com 0.
     */
    @Query(value = """
            SELECT u.id AS userId, u.name AS name, COALESCE(SUM(l.duration_minutes), 0) AS minutes
            FROM users u
            LEFT JOIN goals g ON g.user_id = u.id
            LEFT JOIN study_logs l ON l.goal_id = g.id AND l.study_date BETWEEN :from AND :to
            WHERE u.email <> :excludedEmail AND u.in_ranking = TRUE
            GROUP BY u.id, u.name
            """, nativeQuery = true)
    List<UserMinutes> sumMinutesPerUser(@Param("from") LocalDate from,
                                        @Param("to") LocalDate to,
                                        @Param("excludedEmail") String excludedEmail);
}
