package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос начала новой партии. Поля rows/cols/mines используются только для CUSTOM.
 */
public record NewGameRequest(DifficultyType type, int rows, int cols, int mines) implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
