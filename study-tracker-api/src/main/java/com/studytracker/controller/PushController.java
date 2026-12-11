package com.studytracker.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.request.PushSubscriptionRequestDTO;
import com.studytracker.dto.request.PushUnsubscribeRequestDTO;
import com.studytracker.service.PushService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Notificacoes push: chave publica do servidor, inscrever/cancelar este aparelho e push de teste. */
@RestController
@RequestMapping("/api/push")
@Tag(name = "Notificações push")
public class PushController {

    private final PushService pushService;

    public PushController(PushService pushService) {
        this.pushService = pushService;
    }

    @GetMapping("/public-key")
    public PushService.PublicKey publicKey() {
        return pushService.publicKey();
    }

    @PostMapping("/subscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribe(@Valid @RequestBody PushSubscriptionRequestDTO request) {
        pushService.subscribe(request);
    }

    @PostMapping("/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@Valid @RequestBody PushUnsubscribeRequestDTO request) {
        pushService.unsubscribe(request.endpoint());
    }

    @PostMapping("/test")
    public Map<String, Integer> test() {
        return Map.of("devices", pushService.sendTest());
    }
}
