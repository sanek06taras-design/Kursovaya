package ru.course.minesweeper.server.model.cell;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.server.model.board.RevealContext;

/**
 * Числовая клетка с количеством соседних мин от 1 до 8.
 */
public class NumberCell extends Cell {

    private final int adjacentMines;

    public NumberCell(int row, int col, int adjacentMines) {
        super(row, col);
        if (adjacentMines < 1 || adjacentMines > 8) {
            throw new IllegalArgumentException("adjacentMines must be in 1..8, got: " + adjacentMines);
        }
        this.adjacentMines = adjacentMines;
    }

    @Override
    protected void onOpened(RevealContext ctx) {
        // Числовая клетка не продолжает каскад
    }

    @Override
    public boolean isMine() {
        return false;
    }

    @Override
    public int getAdjacentMines() {
        return adjacentMines;
    }

    @Override
    public CellDto toDto(GameStatus status) {
        CellState state = getState();
        if (state == CellState.FLAGGED) {
            return new CellDto(status == GameStatus.LOST ? CellVisualState.WRONG_FLAG : CellVisualState.FLAGGED, 0);
        }
        if (state == CellState.OPENED) {
            return new CellDto(CellVisualState.OPENED, adjacentMines);
        }
        return new CellDto(CellVisualState.HIDDEN, 0);
    }
}
