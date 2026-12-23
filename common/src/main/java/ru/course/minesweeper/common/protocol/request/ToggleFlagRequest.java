package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос установки или снятия флага на клетке.
 */
public record ToggleFlagRequest(int row, int col) implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
