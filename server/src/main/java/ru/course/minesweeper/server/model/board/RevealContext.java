package ru.course.minesweeper.server.model.board;

import ru.course.minesweeper.server.model.cell.Cell;

/**
 * Контекст обратных вызовов поля при раскрытии клетки.
 */
public interface RevealContext {

    /**
     * Вызывается при каждом успешном открытии клетки.
     *
     * @param cell открытая клетка
     */
    void onCellOpened(Cell cell);

    /**
     * Запрашивает каскадное раскрытие соседей пустой клетки.
     *
     * @param row строка пустой клетки
     * @param col столбец пустой клетки
     */
    void expandFrom(int row, int col);

    /**
     * Вызывается при подрыве на мине.
     *
     * @param mineCell открытая мина
     */
    void onMineHit(Cell mineCell);
}
