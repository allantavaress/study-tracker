package com.studytracker.service;

import java.text.Normalizer;
import java.util.Locale;

import com.studytracker.entity.Goal;
import com.studytracker.entity.StudyScheduleItem;

/**
 * Decide se uma sessao de estudo (pela meta) corresponde a uma materia do cronograma.
 * Item ligado a uma meta: so aquela meta. Sem meta: a categoria ou o titulo da meta igual ao nome da
 * materia, sem diferenciar maiusculas nem acentos ("Portugues" casa com "Português").
 */
public final class ScheduleMatcher {

    private ScheduleMatcher() {
    }

    public static boolean matches(StudyScheduleItem item, Goal goal) {
        if (item.getGoal() != null) {
            return item.getGoal().getId().equals(goal.getId());
        }
        String subject = normalize(item.getSubject());
        return subject.equals(normalize(goal.getCategory())) || subject.equals(normalize(goal.getTitle()));
    }

    static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
