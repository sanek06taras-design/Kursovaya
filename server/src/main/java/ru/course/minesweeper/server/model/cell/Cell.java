package ru.course.minesweeper.server.model.cell;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.server.model.board.RevealContext;

import java.util.Objects;

/**
 * Абстрактная клетка игрового поля, реализующая шаблонный метод открытия.
 */
public abstract class Cell {

    private final int row;
    private final int col;
    private CellState state = CellState.CLOSED;

    protected Cell(int row, int col) {
        if (row < 0 || col < 0) {
            throw new IllegalArgumentException("Cell coordinates must be non-negative");
        }
        this.row = row;
        this.col = col;
    }

    public final int getRow() {
        return row;
    }

    public final int getCol() {
        return col;
    }

    public final CellState getState() {
        return state;
    }

    /**
     * Устанавливает сохранённое состояние клетки (при пересоздании поля или загрузке).
     *
     * @param newState новое состояние
     */
    public final void setState(CellState newState) {
        this.state = Objects.requireNonNull(newState, "state must not be null");
    }

    /**
     * Шаблонный метод открытия клетки.
     *
     * @param ctx контекст раскрытия поля
     * @return {@code true}, если клетка была закрыта и успешно открылась
     */
    public final boolean open(RevealContext ctx) {
        Objects.requireNonNull(ctx, "ctx must not be null");
        if (state != CellState.CLOSED) {
            return false;
        }
        state = CellState.OPENED;
        ctx.onCellOpened(this);
        onOpened(ctx);
        return true;
    }

    /**
     * Переключает флаг на закрытой клетке.
     *
     * @return {@code true}, если состояние изменилось
     */
    public final boolean toggleFlag() {
        if (state == CellState.CLOSED) {
            state = CellState.FLAGGED;
            return true;
        }
        if (state == CellState.FLAGGED) {
            state = CellState.CLOSED;
            return true;
        }
        return false;
    }

    /**
     * Полиморфная реакция конкретной клетки на её открытие.
     *
     * @param ctx контекст раскрытия поля
     */
    protected abstract void onOpened(RevealContext ctx);

    /**
     * Признак того, является ли клетка миной.
     *
     * @return {@code true} для мины
     */
    public abstract boolean isMine();

    /**
     * Количество мин среди 8 соседей (0 для пустой клетки и мины).
     *
     * @return число соседних мин
     */
    public abstract int getAdjacentMines();

    /**
     * Преобразует клетку в DTO с учётом текущего статуса партии.
     *
     * @param status статус игры
     * @return DTO клетки
     */
    public abstract CellDto toDto(GameStatus status);
}
