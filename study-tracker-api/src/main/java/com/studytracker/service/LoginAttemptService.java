package com.studytracker.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.studytracker.exception.ApiException;

/**
 * Protecao simples contra forca bruta no login: apos N falhas consecutivas para a mesma chave
 * (IP + e-mail), bloqueia novas tentativas por alguns minutos. Em memoria (suficiente para uma instancia).
 */
@Component
public class LoginAttemptService {

    private static final int MAX_TRACKED_KEYS = 10_000;

    private static final class State {
        int failures;
        Instant lastFailure;
        Instant blockedUntil;
    }

    private final ConcurrentHashMap<String, State> attempts = new ConcurrentHashMap<>();
    private final Clock clock;
    private final int maxFailures;
    private final Duration lockout;

    public LoginAttemptService(Clock clock,
                               @Value("${app.auth.max-failed-attempts}") int maxFailures,
                               @Value("${app.auth.lockout-minutes}") long lockoutMinutes) {
        this.clock = clock;
        this.maxFailures = maxFailures;
        this.lockout = Duration.ofMinutes(lockoutMinutes);
    }

    /** Lanca 429 se a chave estiver bloqueada. */
    public void assertNotBlocked(String key) {
        State state = attempts.get(key);
        if (state != null && state.blockedUntil != null && clock.instant().isBefore(state.blockedUntil)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Muitas tentativas de login. Aguarde alguns minutos e tente novamente.");
        }
    }

    public void recordFailure(String key) {
        Instant now = clock.instant();
        attempts.compute(key, (k, current) -> {
            State state = (current == null || isStale(current, now)) ? new State() : current;
            state.failures++;
            state.lastFailure = now;
            if (state.failures >= maxFailures) {
                state.blockedUntil = now.plus(lockout);
            }
            return state;
        });
        if (attempts.size() > MAX_TRACKED_KEYS) {
            attempts.values().removeIf(s -> isStale(s, now));
        }
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    /** Estado sem relevancia: bloqueio ja expirou ou a ultima falha e antiga. */
    private boolean isStale(State state, Instant now) {
        if (state.blockedUntil != null) {
            return !now.isBefore(state.blockedUntil);
        }
        return state.lastFailure == null || now.isAfter(state.lastFailure.plus(lockout));
    }
}
