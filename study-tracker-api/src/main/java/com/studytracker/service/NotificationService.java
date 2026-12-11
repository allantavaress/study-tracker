package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.NotificationDTO;
import com.studytracker.entity.Notification;
import com.studytracker.repository.NotificationRepository;

/** Avisos do usuario: o app busca os nao lidos e os mostra (e, com push ativo, chegam com o site fechado). */
@Service
public class NotificationService {

    private final NotificationRepository repository;
    private final CurrentUserProvider currentUser;
    private final PushService pushService;
    private final Clock clock;

    public NotificationService(NotificationRepository repository,
                               CurrentUserProvider currentUser,
                               PushService pushService,
                               Clock clock) {
        this.repository = repository;
        this.currentUser = currentUser;
        this.pushService = pushService;
        this.clock = clock;
    }

    @Transactional
    public void notify(Long userId, String message) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setMessage(message.length() > 255 ? message.substring(0, 255) : message);
        n.setCreatedAt(LocalDateTime.now(clock));
        repository.save(n);
        pushService.sendAfterCommit(userId, n.getMessage());
    }

    @Transactional(readOnly = true)
    public List<NotificationDTO> unread() {
        return repository.findTop20ByUserIdAndReadAtIsNullOrderByIdAsc(currentUser.getUserId()).stream()
                .map(NotificationDTO::from)
                .toList();
    }

    @Transactional
    public void markRead(Long upToId) {
        repository.markRead(currentUser.getUserId(), upToId, LocalDateTime.now(clock));
    }
}
