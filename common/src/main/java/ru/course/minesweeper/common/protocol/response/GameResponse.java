package ru.course.minesweeper.common.protocol.response;

import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.common.protocol.Response;

import java.io.Serial;
import java.util.Objects;

/**
 * Ответ с актуальным состоянием игры.
 */
public record GameResponse(GameDto game) implements Response {
    @Serial
    private static final long serialVersionUID = 1L;

    public GameResponse {
        Objects.requireNonNull(game, "game must not be null");
    }
}
