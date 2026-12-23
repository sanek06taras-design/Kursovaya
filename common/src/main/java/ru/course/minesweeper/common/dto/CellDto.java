package ru.course.minesweeper.common.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * DTO клетки игрового поля.
 *
 * @param state         визуальное состояние клетки
 * @param adjacentMines количество мин вокруг (актуально для OPENED)
 */
public record CellDto(CellVisualState state, int adjacentMines) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public CellDto {
        Objects.requireNonNull(state, "state must not be null");
        if (adjacentMines < 0 || adjacentMines > 8) {
            throw new IllegalArgumentException("adjacentMines must be in 0..8, got: " + adjacentMines);
        }
    }
}
