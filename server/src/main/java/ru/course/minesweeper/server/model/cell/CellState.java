package ru.course.minesweeper.server.model.cell;

/**
 * Внутреннее состояние клетки на сервере.
 */
public enum CellState {
    CLOSED,
    FLAGGED,
    OPENED
}
