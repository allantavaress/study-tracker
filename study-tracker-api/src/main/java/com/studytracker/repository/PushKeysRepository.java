package com.studytracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studytracker.entity.PushKeys;

public interface PushKeysRepository extends JpaRepository<PushKeys, Integer> {
}
