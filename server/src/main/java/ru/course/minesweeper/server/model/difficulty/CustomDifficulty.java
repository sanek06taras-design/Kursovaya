package ru.course.minesweeper.server.model.difficulty;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.server.model.exception.GameException;

/**
 * Пользовательская сложность: строки 5..24, столбцы 5..30, мины 1..rows*cols-9, не рейтинговая.
 */
public class CustomDifficulty extends Difficulty {

    public static final int MIN_ROWS = 5;
    public static final int MAX_ROWS = 24;
    public static final int MIN_COLS = 5;
    public static final int MAX_COLS = 30;

    public CustomDifficulty(int rows, int cols, int mines) {
        super(validateRows(rows), validateCols(cols), validateMines(rows, cols, mines));
    }

    private static int validateRows(int rows) {
        if (rows < MIN_ROWS || rows > MAX_ROWS) {
            throw new GameException(
                    ErrorCode.INVALID_DIFFICULTY,
                    "Количество строк должно быть в диапазоне " + MIN_ROWS + ".." + MAX_ROWS
            );
        }
        return rows;
    }

    private static int validateCols(int cols) {
        if (cols < MIN_COLS || cols > MAX_COLS) {
            throw new GameException(
                    ErrorCode.INVALID_DIFFICULTY,
                    "Количество столбцов должно быть в диапазоне " + MIN_COLS + ".." + MAX_COLS
            );
        }
        return cols;
    }

    private static int validateMines(int rows, int cols, int mines) {
        int maxMines = rows * cols - 9;
        if (mines < 1 || mines > maxMines) {
            throw new GameException(
                    ErrorCode.INVALID_DIFFICULTY,
                    "Количество мин должно быть в диапазоне 1.." + maxMines
            );
        }
        return mines;
    }

    @Override
    public DifficultyType getType() {
        return DifficultyType.CUSTOM;
    }

    @Override
    protected int getScoreMultiplier() {
        return 0;
    }

    @Override
    public boolean isRanked() {
        return false;
    }
}
