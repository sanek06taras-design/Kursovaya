package ru.course.minesweeper.common.protocol.response;

import ru.course.minesweeper.common.dto.PlayerStatsDto;
import ru.course.minesweeper.common.protocol.Response;

import java.io.Serial;
import java.util.Objects;

/**
 * Ответ со статистикой профиля игрока.
 */
public record ProfileResponse(PlayerStatsDto stats) implements Response {
    @Serial
    private static final long serialVersionUID = 1L;

    public ProfileResponse {
        Objects.requireNonNull(stats, "stats must not be null");
    }
}
