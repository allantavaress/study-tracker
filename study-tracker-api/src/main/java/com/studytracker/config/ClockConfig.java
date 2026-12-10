package com.studytracker.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relogio unico da aplicacao. Define o conceito de "hoje" (ofensiva, dashboard) e
 * permite fixar o tempo em testes.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${app.zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
