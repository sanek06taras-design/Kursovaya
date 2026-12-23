package ru.course.minesweeper.server.model.game;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.server.model.board.Board;
import ru.course.minesweeper.server.model.board.MinePlacementStrategy;
import ru.course.minesweeper.server.model.board.Position;
import ru.course.minesweeper.server.model.board.RandomMinePlacement;
import ru.course.minesweeper.server.model.cell.CellState;
import ru.course.minesweeper.server.model.difficulty.Difficulty;
import ru.course.minesweeper.server.model.difficulty.DifficultyFactory;
import ru.course.minesweeper.server.model.exception.GameFinishedException;

import java.util.Objects;

/**
 * Фасад над игровым полем: управляет ходами, таймером, очками и завершением партии.
 */
public class GameSession {

    private final Difficulty difficulty;
    private final Board board;
    private final MinePlacementStrategy minePlacementStrategy;
    private GameListener listener;

    private GameStatus status = GameStatus.NOT_STARTED;
    private long accumulatedMillis = 0L;
    private long startedAtNanos = 0L;
    private boolean timerRunning = false;
    private int moves = 0;
    private int score = 0;
    private boolean newRecord = false;
    private boolean loadedFromSave = false;

    public GameSession(Difficulty difficulty) {
        this(difficulty, new RandomMinePlacement(), null);
    }

    public GameSession(Difficulty difficulty, MinePlacementStrategy minePlacementStrategy) {
        this(difficulty, minePlacementStrategy, null);
    }

    public GameSession(Difficulty difficulty, MinePlacementStrategy minePlacementStrategy, GameListener listener) {
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty must not be null");
        this.minePlacementStrategy = Objects.requireNonNull(minePlacementStrategy, "strategy must not be null");
        this.board = new Board(difficulty.getRows(), difficulty.getCols(), difficulty.getMines());
        this.listener = listener;
    }

    public synchronized void setListener(GameListener listener) {
        this.listener = listener;
    }

    public synchronized Difficulty getDifficulty() {
        return difficulty;
    }

    public synchronized GameStatus getStatus() {
        return status;
    }

    public synchronized int getRows() {
        return board.getRows();
    }

    public synchronized int getCols() {
        return board.getCols();
    }

    public synchronized int getTotalMines() {
        return board.getTotalMines();
    }

    public synchronized int getMinesLeft() {
        return board.getMinesLeft();
    }

    public synchronized int getMoves() {
        return moves;
    }

    public synchronized int getScore() {
        return score;
    }

    public synchronized boolean isNewRecord() {
        return newRecord;
    }

    public synchronized void setNewRecord(boolean newRecord) {
        this.newRecord = newRecord;
    }

    public synchronized boolean isLoadedFromSave() {
        return loadedFromSave;
    }

    /**
     * Создаёт сериализуемый снимок текущего состояния сессии.
     *
     * @return снимок партии
     */
    public synchronized GameSnapshot snapshot() {
        return new GameSnapshot(
                difficulty.getType(),
                board.getRows(),
                board.getCols(),
                board.getTotalMines(),
                status,
                getElapsedMillis(),
                moves,
                board.isMinesPlaced(),
                board.exportMineMask(),
                board.exportStates()
        );
    }

    /**
     * Восстанавливает игровую сессию из ранее сохранённого снимка.
     *
     * @param snapshot снимок партии
     * @param strategy стратегия расстановки мин
     * @param listener слушатель завершения партии
     * @return восстановленная игровая сессия
     */
    public static GameSession restore(
            GameSnapshot snapshot,
            MinePlacementStrategy strategy,
            GameListener listener
    ) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        Difficulty diff = DifficultyFactory.create(
                snapshot.getDifficultyType(),
                snapshot.getRows(),
                snapshot.getCols(),
                snapshot.getTotalMines()
        );
        GameSession session = new GameSession(diff, strategy, listener);
        session.restoreState(
                snapshot.getStatus(),
                snapshot.getElapsedMillis(),
                snapshot.getMoves(),
                snapshot.isMinesPlaced(),
                snapshot.getMineMask(),
                snapshot.getCellStates()
        );
        session.loadedFromSave = true;
        return session;
    }

    public synchronized long getElapsedMillis() {
        if (timerRunning) {
            long deltaMillis = Math.max(0L, (System.nanoTime() - startedAtNanos) / 1_000_000L);
            return accumulatedMillis + deltaMillis;
        }
        return accumulatedMillis;
    }

    /**
     * Открывает клетку по координатам. При первом открытии расставляет мины и запускает таймер.
     *
     * @param row строка
     * @param col столбец
     */
    public synchronized void openCell(int row, int col) {
        ensureNotFinished();
        board.validateBounds(row, col);
        if (board.getCellState(row, col) != CellState.CLOSED) {
            return;
        }

        if (status == GameStatus.NOT_STARTED) {
            board.placeMines(new Position(row, col), minePlacementStrategy);
            status = GameStatus.IN_PROGRESS;
            startTimer();
        }

        boolean opened = board.openCell(row, col);
        if (opened) {
            moves++;
            checkEndConditions();
        }
    }

    /**
     * Устанавливает или снимает флаг с клетки.
     *
     * @param row строка
     * @param col столбец
     */
    public synchronized void toggleFlag(int row, int col) {
        ensureNotFinished();
        board.toggleFlag(row, col);
    }

    /**
     * Выполняет аккордное открытие (chord) вокруг открытой числовой клетки.
     *
     * @param row строка
     * @param col столбец
     */
    public synchronized void chord(int row, int col) {
        ensureNotFinished();
        board.validateBounds(row, col);
        if (status != GameStatus.IN_PROGRESS) {
            return;
        }

        boolean opened = board.chord(row, col);
        if (opened) {
            moves++;
            checkEndConditions();
        }
    }

    /**
     * Преобразует текущее состояние клеток поля в массив DTO.
     *
     * @return массив DTO клеток
     */
    public synchronized CellDto[] toCellDtos() {
        return board.toCellDtos(status);
    }

    /**
     * Внутренний доступ к доске для создания/восстановления снимка.
     */
    synchronized Board getBoardInternal() {
        return board;
    }

    /**
     * Восстанавливает внутреннее состояние сессии из параметров снимка.
     */
    synchronized void restoreState(
            GameStatus status,
            long elapsedMillis,
            int moves,
            boolean minesPlaced,
            boolean[][] mineMask,
            CellState[][] states
    ) {
        this.board.restoreFrom(minesPlaced, mineMask, states);
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.accumulatedMillis = Math.max(0L, elapsedMillis);
        this.moves = Math.max(0, moves);
        this.score = 0;
        this.newRecord = false;
        if (status == GameStatus.IN_PROGRESS) {
            startTimer();
        } else {
            this.timerRunning = false;
        }
    }

    private void ensureNotFinished() {
        if (status == GameStatus.WON || status == GameStatus.LOST) {
            throw new GameFinishedException("Партия уже завершена со статусом " + status);
        }
    }

    private void startTimer() {
        this.startedAtNanos = System.nanoTime();
        this.timerRunning = true;
    }

    private void stopTimer() {
        if (timerRunning) {
            long deltaMillis = Math.max(0L, (System.nanoTime() - startedAtNanos) / 1_000_000L);
            this.accumulatedMillis += deltaMillis;
            this.timerRunning = false;
        }
    }

    private void checkEndConditions() {
        if (board.isMineHit()) {
            stopTimer();
            status = GameStatus.LOST;
            score = 0;
            if (listener != null) {
                listener.onGameFinished(this);
            }
        } else if (board.isAllSafeOpened()) {
            stopTimer();
            board.flagAllMines();
            status = GameStatus.WON;
            score = difficulty.calculateScore(accumulatedMillis);
            if (listener != null) {
                listener.onGameFinished(this);
            }
        }
    }
}
