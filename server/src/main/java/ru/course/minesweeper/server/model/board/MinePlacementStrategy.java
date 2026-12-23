package ru.course.minesweeper.server.model.board;

import java.util.Set;

/**
 * Стратегия расстановки мин на поле с учётом безопасной зоны первого клика.
 */
public interface MinePlacementStrategy {

    /**
     * Выбирает координаты для размещения мин.
     *
     * @param rows       число строк
     * @param cols       число столбцов
     * @param mines      количество мин
     * @param safeCenter центр безопасной зоны 3x3 (клетка первого клика)
     * @return множество координат мин
     */
    Set<Position> placeMines(int rows, int cols, int mines, Position safeCenter);
}
