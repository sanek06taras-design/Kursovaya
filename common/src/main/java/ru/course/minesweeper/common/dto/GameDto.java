package ru.course.minesweeper.common.dto;

import ru.course.minesweeper.common.GameStatus;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Снимок состояния игры для передачи клиенту. Индекс клетки: {@code row * cols + col}.
 */
public record GameDto(
        GameStatus status,
        String difficultyName,
        int rows,
        int cols,
        int totalMines,
        int minesLeft,
        long elapsedMillis,
        int moves,
        int score,
        boolean newRecord,
        CellDto[] cells
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public GameDto {
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(difficultyName, "difficultyName must not be null");
        Objects.requireNonNull(cells, "cells must not be null");
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("rows and cols must be positive");
        }
        if (cells.length != rows * cols) {
            throw new IllegalArgumentException("cells length must equal rows * cols");
        }
        cells = cells.clone();
    }

    @Override
    public CellDto[] cells() {
        return cells.clone();
    }

    /**
     * Возвращает DTO клетки по координатам.
     *
     * @param row строка
     * @param col столбец
     * @return клетка
     */
    public CellDto cellAt(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            throw new IndexOutOfBoundsException("Coordinates out of bounds: (" + row + ", " + col + ")");
        }
        return cells[row * cols + col];
    }
}
