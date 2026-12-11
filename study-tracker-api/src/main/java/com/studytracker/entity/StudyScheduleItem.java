package com.studytracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Uma materia do cronograma. */
@Entity
@Table(name = "study_schedule_items")
@Getter
@Setter
@NoArgsConstructor
public class StudyScheduleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false, length = 80)
    private String subject;

    /** Meta opcional. Sem meta, o item casa com sessoes cuja meta tenha categoria ou titulo igual a subject. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goal_id")
    private Goal goal;

    /** 1 = segunda ... 7 = domingo. So no modo SEMANAL. */
    @Column(name = "day_of_week")
    private Integer dayOfWeek;
}
