package com.studytracker.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studytracker.dto.request.PushSubscriptionRequestDTO;
import com.studytracker.entity.PushSubscription;
import com.studytracker.exception.ApiException;
import com.studytracker.push.PushKeyProvider;
import com.studytracker.push.WebPushCrypto;
import com.studytracker.repository.PushSubscriptionRepository;

/**
 * Notificacoes push (Web Push): chegam no celular/computador mesmo com o site fechado. O envio e feito
 * em segundo plano, depois que a transacao confirma, e inscricoes que o navegador cancelou (404/410)
 * sao apagadas.
 */
@Service
public class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);
    private static final String TITLE = "Study Tracker";

    private final PushSubscriptionRepository repository;
    private final PushKeyProvider keyProvider;
    private final CurrentUserProvider currentUser;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final boolean enabled;
    private final String subject;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "push-sender");
        t.setDaemon(true);
        return t;
    });

    public PushService(PushSubscriptionRepository repository,
                       PushKeyProvider keyProvider,
                       CurrentUserProvider currentUser,
                       ObjectMapper objectMapper,
                       Clock clock,
                       @Value("${app.push.enabled:true}") boolean enabled,
                       @Value("${app.push.subject:mailto:study-tracker@example.com}") String subject) {
        this.repository = repository;
        this.keyProvider = keyProvider;
        this.currentUser = currentUser;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.enabled = enabled;
        this.subject = subject;
    }

    public record PublicKey(boolean enabled, String publicKey, boolean subscribed) {
    }

    @Transactional(readOnly = true)
    public PublicKey publicKey() {
        if (!enabled) return new PublicKey(false, null, false);
        return new PublicKey(true, keyProvider.keys().publicKey(), repository.existsByUserId(currentUser.getUserId()));
    }

    @Transactional
    public void subscribe(PushSubscriptionRequestDTO dto) {
        if (!enabled) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Notificações push estão desativadas no servidor.");
        validate(dto);
        PushSubscription sub = repository.findByEndpoint(dto.endpoint()).orElseGet(PushSubscription::new);
        sub.setUserId(currentUser.getUserId());
        sub.setEndpoint(dto.endpoint());
        sub.setP256dh(dto.keys().p256dh());
        sub.setAuth(dto.keys().auth());
        sub.setCreatedAt(LocalDateTime.now(clock));
        repository.save(sub);
    }

    @Transactional
    public void unsubscribe(String endpoint) {
        repository.findByEndpoint(endpoint)
                .filter(s -> s.getUserId().equals(currentUser.getUserId()))
                .ifPresent(repository::delete);
    }

    /** Envia um push de teste para os aparelhos do usuario logado. */
    @Transactional(readOnly = true)
    public int sendTest() {
        Long userId = currentUser.getUserId();
        List<PushSubscription> subs = repository.findByUserId(userId);
        sendAfterCommit(userId, "Notificações ativadas! Você vai receber os avisos do ranking e do cronograma aqui. 🎉");
        return subs.size();
    }

    /** Agenda o envio para depois da transacao atual (ou ja, se nao houver transacao). */
    public void sendAfterCommit(Long userId, String message) {
        if (!enabled) return;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.execute(() -> sendNow(userId, message));
                }
            });
        } else {
            executor.execute(() -> sendNow(userId, message));
        }
    }

    /** Envio sincrono (usado pelos lembretes agendados e pela fila de envio). */
    public void sendNow(Long userId, String message) {
        if (!enabled) return;
        List<PushSubscription> subs = repository.findByUserId(userId);
        if (subs.isEmpty()) return;
        byte[] payload;
        try {
            payload = objectMapper.writeValueAsBytes(new Payload(TITLE, message, "/"));
        } catch (JsonProcessingException e) {
            payload = message.getBytes(StandardCharsets.UTF_8);
        }
        for (PushSubscription sub : subs) {
            send(sub, payload);
        }
    }

    record Payload(String title, String body, String url) {
    }

    private void send(PushSubscription sub, byte[] payload) {
        try {
            byte[] body = WebPushCrypto.encrypt(payload, sub.getP256dh(), sub.getAuth());
            long exp = clock.instant().getEpochSecond() + 12 * 3600;
            HttpRequest request = HttpRequest.newBuilder(URI.create(sub.getEndpoint()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", WebPushCrypto.vapidAuthorization(sub.getEndpoint(), subject, keyProvider.keys(), exp))
                    .header("Content-Encoding", "aes128gcm")
                    .header("Content-Type", "application/octet-stream")
                    .header("TTL", "86400")
                    .header("Urgency", "normal")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status == 404 || status == 410) {
                repository.findByEndpoint(sub.getEndpoint()).ifPresent(repository::delete);
            } else if (status >= 300) {
                log.warn("Push recusado ({}): {}", status, response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("Falha ao enviar push: {}", e.toString());
        }
    }

    private static void validate(PushSubscriptionRequestDTO dto) {
        URI uri;
        try {
            uri = URI.create(dto.endpoint());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Endereço de notificação inválido.");
        }
        // So servicos de push reais via HTTPS (evita usar o servidor para chamar enderecos arbitrarios)
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || isPrivateHost(uri.getHost())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Endereço de notificação inválido.");
        }
        try {
            if (WebPushCrypto.unb64(dto.keys().p256dh()).length != 65 || WebPushCrypto.unb64(dto.keys().auth()).length != 16) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Chaves de notificação inválidas.");
            }
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Chaves de notificação inválidas.");
        }
    }

    private static boolean isPrivateHost(String host) {
        String h = host.toLowerCase();
        return h.equals("localhost") || h.endsWith(".localhost") || h.endsWith(".local") || h.endsWith(".internal")
                || h.matches("^(127|10|0)\\..*") || h.matches("^192\\.168\\..*") || h.matches("^169\\.254\\..*")
                || h.matches("^172\\.(1[6-9]|2\\d|3[01])\\..*") || h.startsWith("[") || h.matches("^\\d+$");
    }
}
