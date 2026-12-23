package ru.course.minesweeper.server.model.cell;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.server.model.board.RevealContext;

/**
 * Пустая клетка без соседних мин; при открытии запускает каскадное раскрытие.
 */
public class EmptyCell extends Cell {

    public EmptyCell(int row, int col) {
        super(row, col);
    }

    @Override
    protected void onOpened(RevealContext ctx) {
        ctx.expandFrom(getRow(), getCol());
    }

    @Override
    public boolean isMine() {
        return false;
    }

    @Override
    public int getAdjacentMines() {
        return 0;
    }

    @Override
    public CellDto toDto(GameStatus status) {
        CellState state = getState();
        if (state == CellState.FLAGGED) {
            return new CellDto(status == GameStatus.LOST ? CellVisualState.WRONG_FLAG : CellVisualState.FLAGGED, 0);
        }
        if (state == CellState.OPENED) {
            return new CellDto(CellVisualState.OPENED, 0);
        }
        return new CellDto(CellVisualState.HIDDEN, 0);
    }
}
