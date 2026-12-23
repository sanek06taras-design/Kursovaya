package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос входа игрока по никнейму.
 */
public record LoginRequest(String nickname) implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
