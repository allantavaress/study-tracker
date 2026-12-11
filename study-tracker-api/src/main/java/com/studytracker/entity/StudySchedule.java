package com.studytracker.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.studytracker.enums.ScheduleMode;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cronograma do usuario (opcional, um por usuario: a chave e o proprio user_id). */
@Entity
@Table(name = "study_schedules")
@Getter
@Setter
@NoArgsConstructor
public class StudySchedule {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScheduleMode mode;

    /** Modo SEQUENCIAL: indice (em items) da materia da vez. */
    @Column(name = "current_position", nullable = false)
    private int currentPosition;

    /** Modo SEQUENCIAL: quantas vezes a fila inteira ja foi percorrida. */
    @Column(name = "completed_cycles", nullable = false)
    private int completedCycles;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "user_id", nullable = false)
    @OrderBy("sortOrder ASC")
    private List<StudyScheduleItem> items = new ArrayList<>();

    public StudySchedule(Long userId) {
        this.userId = userId;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }
}
