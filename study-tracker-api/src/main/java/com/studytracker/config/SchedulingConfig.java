package com.studytracker.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Habilita os lembretes agendados por push (PushReminderJob). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
