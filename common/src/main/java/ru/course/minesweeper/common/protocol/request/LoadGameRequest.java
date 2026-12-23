package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос загрузки ранее сохранённой игры.
 */
public record LoadGameRequest() implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
