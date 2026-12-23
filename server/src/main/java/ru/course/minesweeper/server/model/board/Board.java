package ru.course.minesweeper.server.model.board;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.server.model.cell.Cell;
import ru.course.minesweeper.server.model.cell.CellState;
import ru.course.minesweeper.server.model.cell.EmptyCell;
import ru.course.minesweeper.server.model.cell.MineCell;
import ru.course.minesweeper.server.model.cell.NumberCell;
import ru.course.minesweeper.server.model.exception.InvalidMoveException;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

/**
 * Игровое поле «Сапёр». Инкапсулирует сетку клеток и операции раскрытия.
 */
public class Board {

    private final int rows;
    private final int cols;
    private final int totalMines;
    private Cell[][] grid;
    private boolean minesPlaced;
    private int openedSafeCells;
    private int flaggedCount;
    private boolean mineHit;

    public Board(int rows, int cols, int totalMines) {
        if (rows <= 0 || cols <= 0 || totalMines <= 0 || totalMines >= rows * cols) {
            throw new IllegalArgumentException("Invalid board parameters");
        }
        this.rows = rows;
        this.cols = cols;
        this.totalMines = totalMines;
        this.grid = new Cell[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                this.grid[r][c] = new EmptyCell(r, c);
            }
        }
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

    public boolean isMinesPlaced() {
        return minesPlaced;
    }

    public boolean isMineHit() {
        return mineHit;
    }

    public int getFlaggedCount() {
        return flaggedCount;
    }

    public int getMinesLeft() {
        return totalMines - flaggedCount;
    }

    public int getOpenedSafeCells() {
        return openedSafeCells;
    }

    public boolean isAllSafeOpened() {
        return minesPlaced && openedSafeCells >= (rows * cols - totalMines);
    }

    /**
     * Проверяет, что координаты находятся в пределах поля.
     *
     * @param row строка
     * @param col столбец
     */
    public void validateBounds(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            throw new InvalidMoveException("Координаты вне поля: (" + row + ", " + col + ")");
        }
    }

    /**
     * Возвращает текущее состояние клетки без раскрытия её типа.
     *
     * @param row строка
     * @param col столбец
     * @return состояние клетки
     */
    public CellState getCellState(int row, int col) {
        validateBounds(row, col);
        return grid[row][col].getState();
    }

    /**
     * Расставляет мины по выбранной стратегии, сохраняя выставленные до первого клика флаги.
     *
     * @param safeCenter клетка первого клика
     * @param strategy   стратегия расстановки мин
     */
    public void placeMines(Position safeCenter, MinePlacementStrategy strategy) {
        Objects.requireNonNull(safeCenter, "safeCenter must not be null");
        Objects.requireNonNull(strategy, "strategy must not be null");
        validateBounds(safeCenter.row(), safeCenter.col());

        Set<Position> minePositions = strategy.placeMines(rows, cols, totalMines, safeCenter);
        if (minePositions.size() != totalMines) {
            throw new IllegalStateException("Expected " + totalMines + " mines, got " + minePositions.size());
        }
        boolean[][] mineMask = new boolean[rows][cols];
        for (Position pos : minePositions) {
            validateBounds(pos.row(), pos.col());
            mineMask[pos.row()][pos.col()] = true;
        }
        CellState[][] preservedStates = exportStates();
        rebuildGrid(mineMask, preservedStates);
        this.minesPlaced = true;
    }

    /**
     * Восстанавливает поле из сохранённых масок мин и состояний клеток.
     *
     * @param minesPlaced флаг расстановки мин
     * @param mineMask    матрица мин
     * @param states      матрица состояний клеток
     */
    public void restoreFrom(boolean minesPlaced, boolean[][] mineMask, CellState[][] states) {
        Objects.requireNonNull(mineMask, "mineMask must not be null");
        Objects.requireNonNull(states, "states must not be null");
        if (mineMask.length != rows || states.length != rows) {
            throw new IllegalArgumentException("Snapshot row count mismatch");
        }
        for (int r = 0; r < rows; r++) {
            if (mineMask[r].length != cols || states[r].length != cols) {
                throw new IllegalArgumentException("Snapshot col count mismatch");
            }
        }
        if (minesPlaced) {
            rebuildGrid(mineMask, states);
        } else {
            this.grid = new Cell[rows][cols];
            this.flaggedCount = 0;
            this.openedSafeCells = 0;
            this.mineHit = false;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    EmptyCell cell = new EmptyCell(r, c);
                    cell.setState(states[r][c]);
                    if (states[r][c] == CellState.FLAGGED) {
                        this.flaggedCount++;
                    }
                    this.grid[r][c] = cell;
                }
            }
        }
        this.minesPlaced = minesPlaced;
    }

    /**
     * Экспортирует копию матрицы мин для сохранения снимка.
     *
     * @return матрица мин
     */
    public boolean[][] exportMineMask() {
        boolean[][] mask = new boolean[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                mask[r][c] = grid[r][c].isMine();
            }
        }
        return mask;
    }

    /**
     * Экспортирует копию матрицы состояний клеток для сохранения снимка.
     *
     * @return матрица состояний
     */
    public CellState[][] exportStates() {
        CellState[][] states = new CellState[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                states[r][c] = grid[r][c].getState();
            }
        }
        return states;
    }

    /**
     * Открывает клетку и при необходимости итеративно раскрывает каскад пустых клеток.
     *
     * @param row строка
     * @param col столбец
     * @return {@code true}, если была открыта хотя бы одна клетка
     */
    public boolean openCell(int row, int col) {
        validateBounds(row, col);
        Queue<Position> queue = new ArrayDeque<>();
        int[] openedNow = {0};

        RevealContext ctx = new RevealContext() {
            @Override
            public void onCellOpened(Cell cell) {
                openedNow[0]++;
                if (!cell.isMine()) {
                    openedSafeCells++;
                }
            }

            @Override
            public void expandFrom(int r, int c) {
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) {
                            continue;
                        }
                        int nr = r + dr;
                        int nc = c + dc;
                        if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                                && grid[nr][nc].getState() == CellState.CLOSED) {
                            queue.add(new Position(nr, nc));
                        }
                    }
                }
            }

            @Override
            public void onMineHit(Cell mineCell) {
                mineHit = true;
            }
        };

        grid[row][col].open(ctx);
        while (!queue.isEmpty()) {
            Position next = queue.poll();
            grid[next.row()][next.col()].open(ctx);
        }
        return openedNow[0] > 0;
    }

    /**
     * Переключает флаг на указанной клетке.
     *
     * @param row строка
     * @param col столбец
     * @return {@code true}, если состояние флага изменилось
     */
    public boolean toggleFlag(int row, int col) {
        validateBounds(row, col);
        Cell cell = grid[row][col];
        CellState before = cell.getState();
        boolean changed = cell.toggleFlag();
        if (changed) {
            if (before == CellState.CLOSED) {
                flaggedCount++;
            } else if (before == CellState.FLAGGED) {
                flaggedCount--;
            }
        }
        return changed;
    }

    /**
     * Выполняет аккордное открытие (chord) вокруг открытой числовой клетки.
     *
     * @param row строка
     * @param col столбец
     * @return {@code true}, если открылась хотя бы одна соседняя клетка
     */
    public boolean chord(int row, int col) {
        validateBounds(row, col);
        Cell cell = grid[row][col];
        if (cell.getState() != CellState.OPENED || cell.getAdjacentMines() <= 0) {
            return false;
        }

        int adjacentFlags = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int nr = row + dr;
                int nc = col + dc;
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                        && grid[nr][nc].getState() == CellState.FLAGGED) {
                    adjacentFlags++;
                }
            }
        }

        if (adjacentFlags != cell.getAdjacentMines()) {
            return false;
        }

        boolean anyOpened = false;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int nr = row + dr;
                int nc = col + dc;
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                        && grid[nr][nc].getState() == CellState.CLOSED) {
                    if (openCell(nr, nc)) {
                        anyOpened = true;
                    }
                }
            }
        }
        return anyOpened;
    }

    /**
     * Автоматически помечает флагом все нераскрытые мины при победе.
     */
    public void flagAllMines() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Cell cell = grid[r][c];
                if (cell.isMine() && cell.getState() == CellState.CLOSED) {
                    cell.toggleFlag();
                    flaggedCount++;
                }
            }
        }
    }

    /**
     * Преобразует все клетки поля в одномерный массив DTO полиморфным вызовом {@link Cell#toDto(GameStatus)}.
     *
     * @param status текущий статус партии
     * @return массив DTO клеток длиной {@code rows * cols}
     */
    public CellDto[] toCellDtos(GameStatus status) {
        CellDto[] result = new CellDto[rows * cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[r * cols + c] = grid[r][c].toDto(status);
            }
        }
        return result;
    }

    private void rebuildGrid(boolean[][] mineMask, CellState[][] states) {
        Cell[][] newGrid = new Cell[rows][cols];
        int newFlagged = 0;
        int newOpenedSafe = 0;
        boolean newMineHit = false;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Cell cell;
                if (mineMask[r][c]) {
                    cell = new MineCell(r, c);
                } else {
                    int adjacent = countAdjacentMines(mineMask, r, c);
                    cell = adjacent > 0 ? new NumberCell(r, c, adjacent) : new EmptyCell(r, c);
                }
                CellState st = states[r][c];
                cell.setState(st);
                if (st == CellState.FLAGGED) {
                    newFlagged++;
                } else if (st == CellState.OPENED) {
                    if (cell.isMine()) {
                        newMineHit = true;
                    } else {
                        newOpenedSafe++;
                    }
                }
                newGrid[r][c] = cell;
            }
        }

        this.grid = newGrid;
        this.flaggedCount = newFlagged;
        this.openedSafeCells = newOpenedSafe;
        this.mineHit = newMineHit;
    }

    private int countAdjacentMines(boolean[][] mineMask, int row, int col) {
        int count = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int nr = row + dr;
                int nc = col + dc;
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && mineMask[nr][nc]) {
                    count++;
                }
            }
        }
        return count;
    }
}
