package com.studytracker.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.studytracker.entity.PushSubscription;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

    List<PushSubscription> findByUserId(Long userId);

    Optional<PushSubscription> findByEndpoint(String endpoint);

    boolean existsByUserId(Long userId);

    @Query("SELECT DISTINCT s.userId FROM PushSubscription s")
    List<Long> findSubscribedUserIds();
}
