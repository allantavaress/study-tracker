package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.studytracker.entity.Goal;
import com.studytracker.entity.StudyScheduleItem;

class ScheduleMatcherTest {

    private static Goal goal(long id, String title, String category) {
        Goal goal = new Goal();
        goal.setId(id);
        goal.setTitle(title);
        goal.setCategory(category);
        return goal;
    }

    private static StudyScheduleItem item(String subject, Goal goal) {
        StudyScheduleItem item = new StudyScheduleItem();
        item.setSubject(subject);
        item.setGoal(goal);
        return item;
    }

    @Test
    void semMetaCasaPelaCategoriaOuTituloIgnorandoAcentosEMaiusculas() {
        Goal portugues = goal(1, "Gramática para o ENEM", "Português");
        assertThat(ScheduleMatcher.matches(item("portugues", null), portugues)).isTrue();
        assertThat(ScheduleMatcher.matches(item("  PORTUGUÊS ", null), portugues)).isTrue();
        assertThat(ScheduleMatcher.matches(item("Gramatica  para o enem", null), portugues)).isTrue();
        assertThat(ScheduleMatcher.matches(item("Matemática", null), portugues)).isFalse();
    }

    @Test
    void comMetaCasaSoComAquelaMeta() {
        Goal a = goal(1, "Álgebra", "Matemática");
        Goal b = goal(2, "Geometria", "Matemática");
        StudyScheduleItem algebra = item("Matemática", a);
        assertThat(ScheduleMatcher.matches(algebra, a)).isTrue();
        assertThat(ScheduleMatcher.matches(algebra, b)).isFalse();
    }
}
