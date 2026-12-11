package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.RankingResponseDTO;
import com.studytracker.dto.response.RankingResponseDTO.Entry;
import com.studytracker.dto.response.RankingResponseDTO.Me;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.entity.RankingSettings;
import com.studytracker.repository.RankingRepository;
import com.studytracker.repository.RankingSettingsRepository;

/**
 * Ranking entre amigos: minutos estudados no periodo, desempate pela ofensiva atual e depois
 * pelo nome. Posicao no estilo competicao (1, 2, 2, 4).
 */
@Service
public class RankingService {

    /** Limites usados no periodo ALL, para manter uma unica consulta sem SQL dinamico. */
    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(9999, 12, 31);

    private final RankingRepository rankingRepository;
    private final RankingSettingsRepository settingsRepository;
    private final GamificationService gamificationService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public RankingService(RankingRepository rankingRepository,
                          RankingSettingsRepository settingsRepository,
                          GamificationService gamificationService,
                          CurrentUserProvider currentUser,
                          Clock clock) {
        this.rankingRepository = rankingRepository;
        this.settingsRepository = settingsRepository;
        this.gamificationService = gamificationService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /** Linha antes de receber posicao. */
    public record Row(Long userId, String name, long minutes, int currentStreak) {
    }

    @Transactional(readOnly = true)
    public RankingResponseDTO getRanking(RankingPeriod period) {
        Long userId = currentUser.getUserId();
        LocalDate today = LocalDate.now(clock);
        RankingPeriodCalculator.Range range = RankingPeriodCalculator.range(period, today);

        List<Row> rows = rankingRepository.sumMinutesPerUser(
                        range.from() == null ? MIN_DATE : range.from(),
                        range.to() == null ? MAX_DATE : range.to(),
                        RankingRepository.SYSTEM_ACCOUNT_EMAIL)
                .stream()
                // Mesma ofensiva "viva" do dashboard: ranking e dashboard nunca divergem.
                .map(r -> new Row(r.getUserId(), r.getName(), r.getMinutes() == null ? 0 : r.getMinutes(),
                        gamificationService.currentSnapshot(r.getUserId()).current()))
                .toList();

        RankingSettings settings = settingsRepository.getSettings();
        List<Entry> entries = withTitles(rank(rows, userId), settings.getFirstTitle(), settings.getLastTitle());
        return new RankingResponseDTO(period, range.from(), range.to(),
                OffsetDateTime.now(clock), entries, me(entries));
    }

    /** Ordena e atribui posicoes. Empate = mesmos minutos e mesma ofensiva; o nome so ordena. */
    static List<Entry> rank(List<Row> rows, Long currentUserId) {
        List<Row> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparingLong(Row::minutes).reversed()
                .thenComparing(Comparator.comparingInt(Row::currentStreak).reversed())
                .thenComparing(Row::name, String.CASE_INSENSITIVE_ORDER));

        List<Entry> entries = new ArrayList<>(sorted.size());
        for (int i = 0; i < sorted.size(); i++) {
            Row row = sorted.get(i);
            int position = i + 1;
            if (i > 0) {
                Row previous = sorted.get(i - 1);
                if (previous.minutes() == row.minutes() && previous.currentStreak() == row.currentStreak()) {
                    position = entries.get(i - 1).position();
                }
            }
            entries.add(new Entry(position, row.userId(), row.name(), row.minutes(), row.currentStreak(),
                    row.userId().equals(currentUserId), null));
        }
        return entries;
    }

    /**
     * Titulos ao vivo: firstTitle para quem esta em 1o (empatados incluidos), lastTitle para quem esta na
     * ultima posicao. So quando ha disputa: 2+ pessoas, o lider ja estudou e nem todos estao empatados.
     */
    static List<Entry> withTitles(List<Entry> entries, String firstTitle, String lastTitle) {
        if (entries.size() < 2 || entries.get(0).minutes() == 0) {
            return entries;
        }
        int lastPosition = entries.get(entries.size() - 1).position();
        if (lastPosition == 1) {
            return entries;
        }
        return entries.stream()
                .map(e -> e.position() == 1 ? e.withTitle(firstTitle)
                        : e.position() == lastPosition ? e.withTitle(lastTitle) : e)
                .toList();
    }

    static Me me(List<Entry> entries) {
        Entry mine = entries.stream().filter(Entry::isCurrentUser).findFirst().orElse(null);
        if (mine == null) {
            return null;
        }
        long leader = entries.get(0).minutes();
        long gapToNext = 0;
        for (Entry entry : entries) {
            if (entry.position() < mine.position()) {
                gapToNext = entry.minutes() - mine.minutes(); // ultimo acima de mim = logo acima
            }
        }
        return new Me(mine.position(), mine.minutes(), gapToNext, leader - mine.minutes());
    }
}
