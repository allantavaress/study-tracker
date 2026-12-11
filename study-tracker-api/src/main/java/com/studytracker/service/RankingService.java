package com.studytracker.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.HallOfFameDTO;
import com.studytracker.dto.response.RankingResponseDTO;
import com.studytracker.dto.response.RankingResponseDTO.Entry;
import com.studytracker.dto.response.RankingResponseDTO.GroupGoal;
import com.studytracker.dto.response.RankingResponseDTO.Me;
import com.studytracker.entity.RankingSettings;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.repository.RankingRepository;
import com.studytracker.repository.RankingSettingsRepository;

/**
 * Ranking entre amigos: minutos estudados no periodo, desempate pela ofensiva atual e depois
 * pelo nome. Posicao no estilo competicao (1, 2, 2, 4).
 */
@Service
public class RankingService {

    /** Semanas mostradas na lista do hall da fama (as contagens usam todas). */
    static final int HALL_OF_FAME_WEEKS = 12;

    private final RankingRepository rankingRepository;
    private final RankingSettingsRepository settingsRepository;
    private final CurrentUserProvider currentUser;
    private final Clock clock;
    private final int minStreakMinutes;

    public RankingService(RankingRepository rankingRepository,
                          RankingSettingsRepository settingsRepository,
                          CurrentUserProvider currentUser,
                          Clock clock,
                          @Value("${app.streak.min-minutes:15}") int minStreakMinutes) {
        this.rankingRepository = rankingRepository;
        this.settingsRepository = settingsRepository;
        this.currentUser = currentUser;
        this.clock = clock;
        this.minStreakMinutes = minStreakMinutes;
    }

    /** Linha antes de receber posicao. */
    public record Row(Long userId, String name, long minutes, int currentStreak) {
    }

    /** Participantes e minutos por dia: duas consultas, independente do numero de pessoas. */
    @Transactional(readOnly = true)
    public RankingData loadData() {
        return new RankingData(
                rankingRepository.findParticipants(RankingRepository.SYSTEM_ACCOUNT_EMAIL),
                rankingRepository.findDailyMinutes(RankingRepository.SYSTEM_ACCOUNT_EMAIL),
                minStreakMinutes);
    }

    @Transactional(readOnly = true)
    public RankingResponseDTO getRanking(RankingPeriod period) {
        Long userId = currentUser.getUserId();
        LocalDate today = LocalDate.now(clock);
        RankingPeriodCalculator.Range range = RankingPeriodCalculator.range(period, today);
        RankingData data = loadData();
        RankingSettings settings = settingsRepository.getSettings();

        // Mesma ofensiva "viva" do dashboard: ranking e dashboard nunca divergem.
        List<Entry> entries = rank(data.rows(range.from(), range.to(), today), userId);
        entries = withPositionChanges(entries, previousPositions(data, range, today));
        entries = withTitles(entries, settings.getFirstTitle(), settings.getLastTitle());

        return new RankingResponseDTO(period, range.from(), range.to(), OffsetDateTime.now(clock),
                entries, me(entries), groupGoal(data, settings, today));
    }

    /**
     * Posicoes do mesmo periodo ate ontem (ofensiva medida ontem), para as setas de subiu/desceu.
     * Vazio quando nao ha como comparar: 1o dia do periodo ou ninguem tinha estudado ate ontem.
     */
    static Map<Long, Integer> previousPositions(RankingData data, RankingPeriodCalculator.Range range, LocalDate today) {
        LocalDate yesterday = today.minusDays(1);
        if (range.from() != null && yesterday.isBefore(range.from())) {
            return Map.of();
        }
        List<Entry> before = rank(data.rows(range.from(), yesterday, yesterday), null);
        if (before.isEmpty() || before.get(0).minutes() == 0) {
            return Map.of();
        }
        Map<Long, Integer> positions = new HashMap<>();
        before.forEach(e -> positions.put(e.userId(), e.position()));
        return positions;
    }

    static List<Entry> withPositionChanges(List<Entry> entries, Map<Long, Integer> previous) {
        if (previous.isEmpty()) {
            return entries;
        }
        return entries.stream()
                .map(e -> {
                    Integer before = previous.get(e.userId());
                    return before == null ? e : e.withPositionChange(before - e.position());
                })
                .toList();
    }

    static GroupGoal groupGoal(RankingData data, RankingSettings settings, LocalDate today) {
        Integer target = settings.getGroupWeeklyGoalMinutes();
        if (target == null || target <= 0) {
            return null;
        }
        RankingPeriodCalculator.Range week = RankingPeriodCalculator.range(RankingPeriod.WEEK, today);
        return new GroupGoal(target, data.totalMinutes(week.from(), week.to()), week.from(), week.to());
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
                    row.userId().equals(currentUserId), null, null));
        }
        return entries;
    }

    /** Ha disputa: 2+ pessoas, o lider ja estudou e nem todos estao empatados. */
    static boolean hasDispute(List<Entry> entries) {
        return entries.size() >= 2 && entries.get(0).minutes() > 0
                && entries.get(entries.size() - 1).position() > 1;
    }

    /**
     * Titulos ao vivo: firstTitle para quem esta em 1o (empatados incluidos), lastTitle para quem esta na
     * ultima posicao. So quando ha disputa.
     */
    static List<Entry> withTitles(List<Entry> entries, String firstTitle, String lastTitle) {
        if (!hasDispute(entries)) {
            return entries;
        }
        int lastPosition = entries.get(entries.size() - 1).position();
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

    // ---------------------------------------------------------------- Hall da fama

    @Transactional(readOnly = true)
    public HallOfFameDTO getHallOfFame() {
        RankingSettings settings = settingsRepository.getSettings();
        return hallOfFame(loadData(), LocalDate.now(clock), currentUser.getUserId(),
                settings.getFirstTitle(), settings.getLastTitle());
    }

    /**
     * Semanas ja fechadas, da mais antiga com estudo ate a passada. Em cada semana so contam os
     * participantes atuais que ja tinham comecado a usar o app (primeiro estudo ate o fim da semana):
     * quem entrou depois nao vira "ultimo" de semanas em que nem existia.
     */
    static HallOfFameDTO hallOfFame(RankingData data, LocalDate today, Long currentUserId,
                                    String firstTitle, String lastTitle) {
        Map<Long, int[]> counts = new LinkedHashMap<>(); // [firsts, lasts, firstStreak, streakAlive]
        data.userIds().forEach(id -> counts.put(id, new int[] {0, 0, 0, 1}));
        List<HallOfFameDTO.Week> weeks = new ArrayList<>();

        LocalDate start = data.firstStudyDate();
        LocalDate thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (start != null) {
            // Da semana passada para tras: a sequencia de 1o lugar e contada ate a primeira semana sem ele
            LocalDate firstMonday = start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            for (LocalDate monday = thisMonday.minusWeeks(1); !monday.isBefore(firstMonday); monday = monday.minusWeeks(1)) {
                LocalDate sunday = monday.plusDays(6);
                List<Long> active = data.userIds().stream()
                        .filter(id -> data.firstStudyDate(id) != null && !data.firstStudyDate(id).isAfter(sunday))
                        .toList();
                List<Entry> entries = rank(data.rows(active, monday, sunday, sunday), currentUserId);
                if (!hasDispute(entries)) {
                    counts.values().forEach(c -> c[3] = 0);
                    continue;
                }
                int lastPosition = entries.get(entries.size() - 1).position();
                List<HallOfFameDTO.Person> first = new ArrayList<>();
                List<HallOfFameDTO.Person> last = new ArrayList<>();
                for (Entry e : entries) {
                    int[] c = counts.get(e.userId());
                    if (e.position() == 1) {
                        first.add(new HallOfFameDTO.Person(e.userId(), e.name(), e.minutes()));
                        c[0]++;
                        if (c[3] == 1) c[2]++;
                    } else {
                        c[3] = 0;
                    }
                    if (e.position() == lastPosition) {
                        last.add(new HallOfFameDTO.Person(e.userId(), e.name(), e.minutes()));
                        c[1]++;
                    }
                }
                // Quem nao estava ativo nesta semana tambem quebra a sequencia
                data.userIds().stream().filter(id -> !active.contains(id)).forEach(id -> counts.get(id)[3] = 0);
                if (weeks.size() < HALL_OF_FAME_WEEKS) {
                    weeks.add(new HallOfFameDTO.Week(monday, sunday, first, last));
                }
            }
        }

        List<HallOfFameDTO.Standing> standings = counts.entrySet().stream()
                .filter(e -> e.getValue()[0] > 0 || e.getValue()[1] > 0)
                .map(e -> new HallOfFameDTO.Standing(e.getKey(), data.name(e.getKey()), e.getValue()[0],
                        e.getValue()[1], e.getValue()[2], e.getKey().equals(currentUserId)))
                .sorted(Comparator.comparingInt(HallOfFameDTO.Standing::firsts).reversed()
                        .thenComparingInt(HallOfFameDTO.Standing::lasts)
                        .thenComparing(HallOfFameDTO.Standing::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new HallOfFameDTO(firstTitle, lastTitle, weeks, standings);
    }
}
