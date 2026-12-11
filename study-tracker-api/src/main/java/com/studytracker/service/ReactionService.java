package com.studytracker.service;

import com.studytracker.dto.request.ReactionRequestDTO;
import com.studytracker.dto.response.ReactionsDTO;
import com.studytracker.entity.Reaction;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.exception.ApiException;
import com.studytracker.repository.RankingRepository;
import com.studytracker.repository.ReactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reacoes 🔥 👏 😂 💪 entre participantes do ranking, com aviso para quem recebe. */
@Service
public class ReactionService {

    public static final List<String> EMOJIS = List.of("🔥", "👏", "😂", "💪");

    private final ReactionRepository reactions;
    private final RankingRepository rankingRepository;
    private final NotificationService notificationService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public ReactionService(ReactionRepository reactions,
                           RankingRepository rankingRepository,
                           NotificationService notificationService,
                           CurrentUserProvider currentUser,
                           Clock clock) {
        this.reactions = reactions;
        this.rankingRepository = rankingRepository;
        this.notificationService = notificationService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReactionsDTO getWeek() {
        LocalDate today = LocalDate.now(clock);
        RankingPeriodCalculator.Range week = RankingPeriodCalculator.range(RankingPeriod.WEEK, today);
        Long me = currentUser.getUserId();
        Map<Long, Map<String, Long>> counts = new HashMap<>();
        Map<Long, List<String>> mine = new HashMap<>();
        for (Reaction r : reactions.findByReactionDateBetween(week.from(), week.to())) {
            counts.computeIfAbsent(r.getToUserId(), k -> new LinkedHashMap<>()).merge(r.getEmoji(), 1L, Long::sum);
            if (r.getFromUserId().equals(me) && today.equals(r.getReactionDate())) {
                mine.computeIfAbsent(r.getToUserId(), k -> new ArrayList<>()).add(r.getEmoji());
            }
        }
        List<ReactionsDTO.Item> items = participants().keySet().stream()
                .map(id -> {
                    Map<String, Long> ordered = new LinkedHashMap<>();
                    Map<String, Long> received = counts.getOrDefault(id, Map.of());
                    EMOJIS.forEach(e -> {
                        if (received.containsKey(e)) ordered.put(e, received.get(e));
                    });
                    return new ReactionsDTO.Item(id, ordered, mine.getOrDefault(id, List.of()));
                })
                .toList();
        return new ReactionsDTO(week.from(), week.to(), EMOJIS, items);
    }

    /** Da ou tira (se ja deu hoje) uma reacao. */
    @Transactional
    public ReactionsDTO toggle(ReactionRequestDTO dto) {
        Long me = currentUser.getUserId();
        if (!EMOJIS.contains(dto.emoji())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reação inválida.");
        }
        if (me.equals(dto.toUserId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Não dá para reagir a você mesmo. 😉");
        }
        Map<Long, String> participants = participants();
        if (!participants.containsKey(me)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Só quem participa do ranking pode reagir.");
        }
        if (!participants.containsKey(dto.toUserId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Essa pessoa não está no ranking.");
        }
        LocalDate today = LocalDate.now(clock);
        var existing = reactions.findByFromUserIdAndToUserIdAndEmojiAndReactionDate(me, dto.toUserId(), dto.emoji(), today);
        if (existing.isPresent()) {
            reactions.delete(existing.get());
        } else {
            boolean firstToday = EMOJIS.stream().noneMatch(e ->
                    reactions.findByFromUserIdAndToUserIdAndEmojiAndReactionDate(me, dto.toUserId(), e, today).isPresent());
            Reaction reaction = new Reaction();
            reaction.setFromUserId(me);
            reaction.setToUserId(dto.toUserId());
            reaction.setEmoji(dto.emoji());
            reaction.setReactionDate(today);
            reaction.setCreatedAt(LocalDateTime.now(clock));
            reactions.save(reaction);
            if (firstToday) {
                // Um aviso por pessoa por dia, mesmo que ela mande varias reacoes
                notificationService.notify(dto.toUserId(), "%s %s reagiu ao seu desempenho no ranking!"
                        .formatted(dto.emoji(), participants.get(me)));
            }
        }
        reactions.flush();
        return getWeek();
    }

    private Map<Long, String> participants() {
        Map<Long, String> map = new LinkedHashMap<>();
        rankingRepository.findParticipants(RankingRepository.SYSTEM_ACCOUNT_EMAIL)
                .forEach(p -> map.put(p.getUserId(), p.getName()));
        return map;
    }
}
