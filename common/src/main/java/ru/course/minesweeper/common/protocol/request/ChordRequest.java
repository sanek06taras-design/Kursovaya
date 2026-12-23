package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос аккордного открытия соседей (chord) вокруг открытой числовой клетки.
 */
public record ChordRequest(int row, int col) implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
