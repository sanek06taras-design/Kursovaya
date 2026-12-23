package ru.course.minesweeper.server.model.leaderboard;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.dto.LeaderboardEntryDto;
import ru.course.minesweeper.server.model.difficulty.Difficulty;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Таблица рекордов: хранит топ-10 результатов для каждой рейтинговой сложности.
 */
public class Leaderboard implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    public static final int MAX_ENTRIES_PER_DIFFICULTY = 10;

    private final Map<DifficultyType, List<LeaderboardEntry>> tables = new EnumMap<>(DifficultyType.class);

    /**
     * Добавляет результат в таблицу рекордов, если сложность рейтинговая.
     *
     * @param difficulty сложность
     * @param entry      новая запись
     * @return {@code true}, если запись попала в топ-10
     */
    public synchronized boolean add(Difficulty difficulty, LeaderboardEntry entry) {
        Objects.requireNonNull(difficulty, "difficulty must not be null");
        Objects.requireNonNull(entry, "entry must not be null");
        if (!difficulty.isRanked()) {
            return false;
        }
        List<LeaderboardEntry> list = tables.computeIfAbsent(difficulty.getType(), k -> new ArrayList<>());
        list.add(entry);
        Collections.sort(list);
        if (list.size() > MAX_ENTRIES_PER_DIFFICULTY) {
            list.subList(MAX_ENTRIES_PER_DIFFICULTY, list.size()).clear();
        }
        return list.contains(entry);
    }

    /**
     * Возвращает список записей для указанной сложности в формате DTO с пронумерованными местами.
     *
     * @param type тип сложности
     * @return неизменяемый список записей
     */
    public synchronized List<LeaderboardEntryDto> toDtoList(DifficultyType type) {
        if (type == null) {
            return List.of();
        }
        List<LeaderboardEntry> list = tables.getOrDefault(type, List.of());
        List<LeaderboardEntryDto> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            LeaderboardEntry e = list.get(i);
            result.add(new LeaderboardEntryDto(
                    i + 1,
                    e.getNickname(),
                    e.getScore(),
                    e.getTimeMillis(),
                    e.getFinishedAtEpochMs()
            ));
        }
        return Collections.unmodifiableList(result);
    }
}
