package com.studytracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studytracker.entity.StudySchedule;

/** A chave do cronograma e o id do usuario. */
public interface StudyScheduleRepository extends JpaRepository<StudySchedule, Long> {
}
