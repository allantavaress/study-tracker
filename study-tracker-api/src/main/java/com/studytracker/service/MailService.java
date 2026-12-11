package com.studytracker.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Envio de e-mail pela API do Resend (plano gratis: 3 mil por mes). Sem RESEND_API_KEY e MAIL_FROM,
 * fica desligado e "Esqueci minha senha" nao aparece no login.
 * O envio e em segundo plano: a resposta da API leva o mesmo tempo exista ou nao a conta.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final String apiKey;
    private final String from;
    private final String apiUrl;
    private final ObjectMapper objectMapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "mail-sender");
        t.setDaemon(true);
        return t;
    });

    public MailService(@Value("${app.mail.resend-api-key:}") String apiKey,
                       @Value("${app.mail.from:}") String from,
                       @Value("${app.mail.api-url:https://api.resend.com/emails}") String apiUrl,
                       ObjectMapper objectMapper) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.from = from == null ? "" : from.trim();
        this.apiUrl = apiUrl;
        this.objectMapper = objectMapper;
    }

    public boolean isEnabled() {
        return !apiKey.isEmpty() && !from.isEmpty();
    }

    public void sendAsync(String to, String subject, String html) {
        if (!isEnabled()) return;
        executor.submit(() -> send(to, subject, html));
    }

    void send(String to, String subject, String html) {
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                    "from", from, "to", List.of(to), "subject", subject, "html", html));
            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                log.warn("Envio de e-mail falhou: HTTP {} {}", response.statusCode(), response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("Envio de e-mail falhou: {}", e.toString());
        }
    }
}
