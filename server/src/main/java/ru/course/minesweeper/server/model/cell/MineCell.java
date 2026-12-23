package ru.course.minesweeper.server.model.cell;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.server.model.board.RevealContext;

/**
 * Клетка с миной; при открытии приводит к поражению.
 */
public class MineCell extends Cell {

    public MineCell(int row, int col) {
        super(row, col);
    }

    @Override
    protected void onOpened(RevealContext ctx) {
        ctx.onMineHit(this);
    }

    @Override
    public boolean isMine() {
        return true;
    }

    @Override
    public int getAdjacentMines() {
        return 0;
    }

    @Override
    public CellDto toDto(GameStatus status) {
        CellState state = getState();
        if (state == CellState.OPENED) {
            return new CellDto(CellVisualState.EXPLODED, 0);
        }
        if (state == CellState.FLAGGED) {
            return new CellDto(CellVisualState.FLAGGED, 0);
        }
        if (status == GameStatus.LOST) {
            return new CellDto(CellVisualState.MINE, 0);
        }
        if (status == GameStatus.WON) {
            return new CellDto(CellVisualState.FLAGGED, 0);
        }
        return new CellDto(CellVisualState.HIDDEN, 0);
    }
}
