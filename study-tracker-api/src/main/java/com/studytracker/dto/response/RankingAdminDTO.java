package com.studytracker.dto.response;

import java.util.List;

/** Painel do admin: titulos atuais e todas as contas, participando ou nao do ranking. */
public record RankingAdminDTO(String firstTitle, String lastTitle, Integer groupWeeklyGoalMinutes, List<Member> members) {

    public record Member(Long id, String name, String email, boolean inRanking) {
    }
}
