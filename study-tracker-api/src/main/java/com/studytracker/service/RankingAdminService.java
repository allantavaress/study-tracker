package com.studytracker.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.request.RankingTitlesRequestDTO;
import com.studytracker.dto.response.RankingAdminDTO;
import com.studytracker.dto.response.RankingAdminDTO.Member;
import com.studytracker.entity.RankingSettings;
import com.studytracker.entity.User;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.RankingRepository;
import com.studytracker.repository.RankingSettingsRepository;
import com.studytracker.repository.UserRepository;

/** Gestao do ranking, so para o admin: quem participa e quais sao os titulos. */
@Service
public class RankingAdminService {

    private final AdminService adminService;
    private final UserRepository userRepository;
    private final RankingSettingsRepository settingsRepository;

    public RankingAdminService(AdminService adminService,
                               UserRepository userRepository,
                               RankingSettingsRepository settingsRepository) {
        this.adminService = adminService;
        this.userRepository = userRepository;
        this.settingsRepository = settingsRepository;
    }

    @Transactional(readOnly = true)
    public RankingAdminDTO get() {
        adminService.requireAdmin();
        RankingSettings settings = settingsRepository.getSettings();
        List<Member> members = userRepository.findAll().stream()
                .filter(u -> !RankingRepository.SYSTEM_ACCOUNT_EMAIL.equalsIgnoreCase(u.getEmail()))
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .map(u -> new Member(u.getId(), u.getName(), u.getEmail(), u.isInRanking()))
                .toList();
        return new RankingAdminDTO(settings.getFirstTitle(), settings.getLastTitle(),
                settings.getGroupWeeklyGoalMinutes(), members);
    }

    @Transactional
    public RankingAdminDTO setMember(Long userId, boolean inRanking) {
        adminService.requireAdmin();
        User user = userRepository.findById(userId)
                .filter(u -> !RankingRepository.SYSTEM_ACCOUNT_EMAIL.equalsIgnoreCase(u.getEmail()))
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        user.setInRanking(inRanking);
        userRepository.save(user);
        return get();
    }

    @Transactional
    public RankingAdminDTO setTitles(RankingTitlesRequestDTO request) {
        adminService.requireAdmin();
        RankingSettings settings = settingsRepository.getSettings();
        settings.setFirstTitle(clean(request.firstTitle()));
        settings.setLastTitle(clean(request.lastTitle()));
        settingsRepository.save(settings);
        return get();
    }

    /** Meta semanal do grupo em minutos; nulo ou 0 = sem meta. */
    @Transactional
    public RankingAdminDTO setGroupGoal(Integer minutes) {
        adminService.requireAdmin();
        RankingSettings settings = settingsRepository.getSettings();
        settings.setGroupWeeklyGoalMinutes(minutes == null || minutes <= 0 ? null : minutes);
        settingsRepository.save(settings);
        return get();
    }

    private static String clean(String title) {
        return title == null || title.isBlank() ? null : title.trim().replaceAll("\\s+", " ");
    }
}
