package com.studytracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studytracker.entity.RankingSettings;

public interface RankingSettingsRepository extends JpaRepository<RankingSettings, Integer> {

    default RankingSettings getSettings() {
        return findById(RankingSettings.SINGLETON_ID).orElseGet(() -> {
            RankingSettings settings = new RankingSettings();
            settings.setId(RankingSettings.SINGLETON_ID);
            return settings; // a V6 sempre cria a linha; aqui so por seguranca (save fica com quem altera)
        });
    }
}
