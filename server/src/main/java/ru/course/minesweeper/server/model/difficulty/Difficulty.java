package ru.course.minesweeper.server.model.difficulty;

import ru.course.minesweeper.common.DifficultyType;

/**
 * Абстрактный уровень сложности с параметрами поля и формулой подсчёта очков.
 */
public abstract class Difficulty {

    private final int rows;
    private final int cols;
    private final int mines;

    protected Difficulty(int rows, int cols, int mines) {
        if (rows <= 0 || cols <= 0 || mines <= 0) {
            throw new IllegalArgumentException("Difficulty dimensions and mines must be positive");
        }
        this.rows = rows;
        this.cols = cols;
        this.mines = mines;
    }

    public final int getRows() {
        return rows;
    }

    public final int getCols() {
        return cols;
    }

    public final int getMines() {
        return mines;
    }

    /**
     * Возвращает тип сложности.
     *
     * @return тип сложности
     */
    public abstract DifficultyType getType();

    /**
     * Множитель очков для данной сложности.
     *
     * @return множитель
     */
    protected abstract int getScoreMultiplier();

    /**
     * Участвует ли сложность в таблице рекордов.
     *
     * @return {@code true} для стандартных сложностей
     */
    public boolean isRanked() {
        return true;
    }

    /**
     * Вычисляет набранные очки за победу.
     *
     * @param elapsedMillis длительность партии в миллисекундах
     * @return количество очков
     */
    public final int calculateScore(long elapsedMillis) {
        long seconds = Math.max(0L, elapsedMillis) / 1000L;
        return (int) (Math.max(0L, 1000L - seconds) * getScoreMultiplier());
    }
}
