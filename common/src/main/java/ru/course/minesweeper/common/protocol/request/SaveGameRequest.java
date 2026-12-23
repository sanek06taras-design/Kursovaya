package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос сохранения текущей игры.
 */
public record SaveGameRequest() implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
