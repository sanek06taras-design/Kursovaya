package ru.course.minesweeper.common.dto;

/**
 * Визуальное состояние клетки для отображения на клиенте.
 */
public enum CellVisualState {
    HIDDEN,
    FLAGGED,
    OPENED,
    MINE,
    EXPLODED,
    WRONG_FLAG
}
