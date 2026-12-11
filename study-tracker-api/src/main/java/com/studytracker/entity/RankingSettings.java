package com.studytracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Linha unica (id = 1) com os titulos do ranking, criada pela migration V6. */
@Entity
@Table(name = "ranking_settings")
@Getter
@Setter
@NoArgsConstructor
public class RankingSettings {

    public static final int SINGLETON_ID = 1;

    @Id
    private Integer id;

    @Column(name = "first_title", length = 40)
    private String firstTitle;

    @Column(name = "last_title", length = 40)
    private String lastTitle;

    /** Meta semanal do grupo em minutos (nulo = sem meta). */
    @Column(name = "group_weekly_goal_minutes")
    private Integer groupWeeklyGoalMinutes;
}
