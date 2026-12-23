package ru.course.minesweeper.common.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Запись таблицы рекордов для передачи клиенту.
 */
public record LeaderboardEntryDto(
        int rank,
        String nickname,
        int score,
        long timeMillis,
        long finishedAtEpochMs
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public LeaderboardEntryDto {
        Objects.requireNonNull(nickname, "nickname must not be null");
        if (rank < 1) {
            throw new IllegalArgumentException("rank must be >= 1");
        }
        if (score < 0 || timeMillis < 0) {
            throw new IllegalArgumentException("score and timeMillis must be non-negative");
        }
    }
}
