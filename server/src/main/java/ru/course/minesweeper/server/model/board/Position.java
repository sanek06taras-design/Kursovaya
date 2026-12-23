package ru.course.minesweeper.server.model.board;

import java.io.Serial;
import java.io.Serializable;

/**
 * Координаты клетки на поле.
 */
public record Position(int row, int col) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
