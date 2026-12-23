package ru.course.minesweeper.server.model.game;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.server.model.cell.CellState;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Сериализуемый снимок (Memento) незавершённой игровой партии.
 */
public final class GameSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final DifficultyType difficultyType;
    private final int rows;
    private final int cols;
    private final int totalMines;
    private final GameStatus status;
    private final long elapsedMillis;
    private final int moves;
    private final boolean minesPlaced;
    private final boolean[][] mineMask;
    private final CellState[][] cellStates;

    public GameSnapshot(
            DifficultyType difficultyType,
            int rows,
            int cols,
            int totalMines,
            GameStatus status,
            long elapsedMillis,
            int moves,
            boolean minesPlaced,
            boolean[][] mineMask,
            CellState[][] cellStates
    ) {
        this.difficultyType = Objects.requireNonNull(difficultyType, "difficultyType must not be null");
        this.rows = rows;
        this.cols = cols;
        this.totalMines = totalMines;
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.elapsedMillis = Math.max(0L, elapsedMillis);
        this.moves = Math.max(0, moves);
        this.minesPlaced = minesPlaced;
        this.mineMask = copyBooleanMatrix(mineMask);
        this.cellStates = copyStateMatrix(cellStates);
    }

    public DifficultyType getDifficultyType() {
        return difficultyType;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int getTotalMines() {
        return totalMines;
    }

    public GameStatus getStatus() {
        return status;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public int getMoves() {
        return moves;
    }

    public boolean isMinesPlaced() {
        return minesPlaced;
    }

    public boolean[][] getMineMask() {
        return copyBooleanMatrix(mineMask);
    }

    public CellState[][] getCellStates() {
        return copyStateMatrix(cellStates);
    }

    private static boolean[][] copyBooleanMatrix(boolean[][] source) {
        Objects.requireNonNull(source, "mineMask must not be null");
        boolean[][] copy = new boolean[source.length][];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i].clone();
        }
        return copy;
    }

    private static CellState[][] copyStateMatrix(CellState[][] source) {
        Objects.requireNonNull(source, "cellStates must not be null");
        CellState[][] copy = new CellState[source.length][];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i].clone();
        }
        return copy;
    }
}
