package ru.course.minesweeper.common.dto;

import ru.course.minesweeper.common.DifficultyType;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Статистика игрока для передачи по сети.
 */
public record PlayerStatsDto(
        String nickname,
        int gamesPlayed,
        int gamesWon,
        Map<DifficultyType, Long> bestTimeMillis,
        boolean hasSavedGame
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public PlayerStatsDto {
        Objects.requireNonNull(nickname, "nickname must not be null");
        if (gamesPlayed < 0 || gamesWon < 0 || gamesWon > gamesPlayed) {
            throw new IllegalArgumentException("Invalid games stats: played=" + gamesPlayed + ", won=" + gamesWon);
        }
        bestTimeMillis = bestTimeMillis == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(bestTimeMillis));
    }
}
