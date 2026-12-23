package ru.course.minesweeper.client.net;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.common.dto.LeaderboardEntryDto;
import ru.course.minesweeper.common.dto.PlayerStatsDto;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.ChordRequest;
import ru.course.minesweeper.common.protocol.request.GetLeaderboardRequest;
import ru.course.minesweeper.common.protocol.request.GetProfileRequest;
import ru.course.minesweeper.common.protocol.request.GetStateRequest;
import ru.course.minesweeper.common.protocol.request.LoadGameRequest;
import ru.course.minesweeper.common.protocol.request.LoginRequest;
import ru.course.minesweeper.common.protocol.request.LogoutRequest;
import ru.course.minesweeper.common.protocol.request.NewGameRequest;
import ru.course.minesweeper.common.protocol.request.OpenCellRequest;
import ru.course.minesweeper.common.protocol.request.SaveGameRequest;
import ru.course.minesweeper.common.protocol.request.ToggleFlagRequest;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.common.protocol.response.LeaderboardResponse;
import ru.course.minesweeper.common.protocol.response.OkResponse;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Локальная заглушка {@link ServerGateway} для автономного запуска GUI ({@code --mock}) и тестов без сервера.
 */
public class MockServerGateway implements ServerGateway {

    private static final Pattern NICK_PATTERN = Pattern.compile("^[A-Za-zА-Яа-я0-9_]{3,16}$");

    private boolean connected;
    private String nickname;
    private int gamesPlayed;
    private int gamesWon;
    private int rows = 9;
    private int cols = 9;
    private int totalMines = 10;
    private String difficultyName = DifficultyType.BEGINNER.getDisplayName();
    private GameStatus status = GameStatus.NOT_STARTED;
    private boolean[][] mines;
    private boolean[][] opened;
    private boolean[][] flagged;
    private boolean minesPlaced;
    private int moves;
    private long startedAtMs;
    private long elapsedMillis;
    private boolean hasGame;
    private boolean hasSaved;
    private GameDto savedGameCopy;
    private Response forcedNextResponse;

    /**
     * Задаёт принудительный ответ на следующий запрос (удобно в модульных тестах).
     *
     * @param response ответ, который будет возвращён один раз
     */
    public synchronized void setForcedNextResponse(Response response) {
        this.forcedNextResponse = response;
    }

    @Override
    public synchronized void connect(String host, int port) {
        this.connected = true;
    }

    @Override
    public synchronized boolean isConnected() {
        return connected;
    }

    @Override
    public synchronized Response send(Request request) throws ServerException {
        if (!connected) {
            throw new ServerException("MockServerGateway не подключён");
        }
        if (forcedNextResponse != null) {
            Response resp = forcedNextResponse;
            forcedNextResponse = null;
            return resp;
        }
        if (request instanceof LoginRequest login) {
            if (login.nickname() == null || !NICK_PATTERN.matcher(login.nickname()).matches()) {
                return new ErrorResponse(ErrorCode.INVALID_NICKNAME, "Некорректный никнейм");
            }
            this.nickname = login.nickname();
            return new ProfileResponse(buildStats());
        }
        if (request instanceof LogoutRequest) {
            this.nickname = null;
            this.hasGame = false;
            return new OkResponse();
        }
        if (nickname == null) {
            return new ErrorResponse(ErrorCode.NOT_LOGGED_IN, "Необходимо войти");
        }
        if (request instanceof GetProfileRequest) {
            return new ProfileResponse(buildStats());
        }
        if (request instanceof GetLeaderboardRequest lb) {
            DifficultyType type = lb.type() == null ? DifficultyType.BEGINNER : lb.type();
            List<LeaderboardEntryDto> entries = List.of(
                    new LeaderboardEntryDto(1, "DemoPro", 950, 12_500L, System.currentTimeMillis() - 60_000L),
                    new LeaderboardEntryDto(2, nickname, 880, 24_000L, System.currentTimeMillis())
            );
            return new LeaderboardResponse(type, entries);
        }
        if (request instanceof NewGameRequest ng) {
            startNewGame(ng);
            return new GameResponse(buildDto());
        }
        if (request instanceof LoadGameRequest) {
            if (!hasSaved || savedGameCopy == null) {
                return new ErrorResponse(ErrorCode.NO_SAVED_GAME, "Сохранённая партия не найдена");
            }
            return new GameResponse(savedGameCopy);
        }
        if (!hasGame) {
            return new ErrorResponse(ErrorCode.NO_ACTIVE_GAME, "Нет активной игры");
        }
        if (request instanceof GetStateRequest) {
            return new GameResponse(buildDto());
        }
        if (request instanceof SaveGameRequest) {
            if (status != GameStatus.IN_PROGRESS) {
                return new ErrorResponse(ErrorCode.INVALID_MOVE, "Сохранять можно только активную игру");
            }
            this.hasSaved = true;
            this.savedGameCopy = buildDto();
            return new OkResponse();
        }
        if (status == GameStatus.WON || status == GameStatus.LOST) {
            return new ErrorResponse(ErrorCode.GAME_FINISHED, "Партия уже завершена");
        }
        if (request instanceof OpenCellRequest open) {
            return handleOpen(open.row(), open.col());
        }
        if (request instanceof ToggleFlagRequest flag) {
            return handleFlag(flag.row(), flag.col());
        }
        if (request instanceof ChordRequest chord) {
            return handleChord(chord.row(), chord.col());
        }
        return new ErrorResponse(ErrorCode.INTERNAL, "Неподдерживаемый запрос в mock");
    }

    @Override
    public synchronized void close() {
        this.connected = false;
    }

    private void startNewGame(NewGameRequest ng) {
        DifficultyType type = ng.type() == null ? DifficultyType.BEGINNER : ng.type();
        switch (type) {
            case BEGINNER -> {
                rows = 9;
                cols = 9;
                totalMines = 10;
            }
            case INTERMEDIATE -> {
                rows = 16;
                cols = 16;
                totalMines = 40;
            }
            case EXPERT -> {
                rows = 16;
                cols = 30;
                totalMines = 99;
            }
            case CUSTOM -> {
                rows = Math.max(5, Math.min(24, ng.rows()));
                cols = Math.max(5, Math.min(30, ng.cols()));
                totalMines = Math.max(1, Math.min(rows * cols - 9, ng.mines()));
            }
        }
        difficultyName = type.getDisplayName();
        mines = new boolean[rows][cols];
        opened = new boolean[rows][cols];
        flagged = new boolean[rows][cols];
        minesPlaced = false;
        status = GameStatus.NOT_STARTED;
        moves = 0;
        elapsedMillis = 0L;
        hasGame = true;
    }

    private Response handleOpen(int r, int c) {
        if (r < 0 || r >= rows || c < 0 || c >= cols) {
            return new ErrorResponse(ErrorCode.INVALID_MOVE, "Координаты вне поля");
        }
        if (flagged[r][c] || opened[r][c]) {
            return new GameResponse(buildDto());
        }
        if (!minesPlaced) {
            placeMockMines(r, c);
            minesPlaced = true;
            status = GameStatus.IN_PROGRESS;
            startedAtMs = System.currentTimeMillis();
        }
        revealIterative(r, c);
        moves++;
        checkWinLoss();
        return new GameResponse(buildDto());
    }

    private Response handleFlag(int r, int c) {
        if (r < 0 || r >= rows || c < 0 || c >= cols) {
            return new ErrorResponse(ErrorCode.INVALID_MOVE, "Координаты вне поля");
        }
        if (!opened[r][c]) {
            flagged[r][c] = !flagged[r][c];
        }
        return new GameResponse(buildDto());
    }

    private Response handleChord(int r, int c) {
        if (r < 0 || r >= rows || c < 0 || c >= cols) {
            return new ErrorResponse(ErrorCode.INVALID_MOVE, "Координаты вне поля");
        }
        if (!opened[r][c]) {
            return new GameResponse(buildDto());
        }
        int adj = countMines(r, c);
        int flags = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                int nr = r + dr;
                int nc = c + dc;
                if ((dr != 0 || dc != 0) && nr >= 0 && nr < rows && nc >= 0 && nc < cols && flagged[nr][nc]) {
                    flags++;
                }
            }
        }
        if (adj > 0 && flags == adj) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nr = r + dr;
                    int nc = c + dc;
                    if ((dr != 0 || dc != 0) && nr >= 0 && nr < rows && nc >= 0 && nc < cols
                            && !flagged[nr][nc] && !opened[nr][nc]) {
                        revealIterative(nr, nc);
                    }
                }
            }
            moves++;
            checkWinLoss();
        }
        return new GameResponse(buildDto());
    }

    private void placeMockMines(int safeR, int safeC) {
        List<int[]> candidates = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (Math.abs(r - safeR) <= 1 && Math.abs(c - safeC) <= 1) {
                    continue;
                }
                candidates.add(new int[]{r, c});
            }
        }
        Collections.shuffle(candidates, new Random(42L));
        for (int i = 0; i < Math.min(totalMines, candidates.size()); i++) {
            int[] pos = candidates.get(i);
            mines[pos[0]][pos[1]] = true;
        }
    }

    private void revealIterative(int startR, int startC) {
        Queue<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startR, startC});
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            int r = p[0];
            int c = p[1];
            if (opened[r][c] || flagged[r][c]) {
                continue;
            }
            opened[r][c] = true;
            if (!mines[r][c] && countMines(r, c) == 0) {
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        int nr = r + dr;
                        int nc = c + dc;
                        if ((dr != 0 || dc != 0) && nr >= 0 && nr < rows && nc >= 0 && nc < cols
                                && !opened[nr][nc] && !flagged[nr][nc]) {
                            queue.add(new int[]{nr, nc});
                        }
                    }
                }
            }
        }
    }

    private void checkWinLoss() {
        int safeOpened = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (opened[r][c] && mines[r][c]) {
                    status = GameStatus.LOST;
                    elapsedMillis = System.currentTimeMillis() - startedAtMs;
                    gamesPlayed++;
                    return;
                }
                if (opened[r][c] && !mines[r][c]) {
                    safeOpened++;
                }
            }
        }
        if (safeOpened >= rows * cols - totalMines) {
            status = GameStatus.WON;
            elapsedMillis = System.currentTimeMillis() - startedAtMs;
            gamesPlayed++;
            gamesWon++;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (mines[r][c]) {
                        flagged[r][c] = true;
                    }
                }
            }
        }
    }

    private int countMines(int r, int c) {
        int count = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                int nr = r + dr;
                int nc = c + dc;
                if ((dr != 0 || dc != 0) && nr >= 0 && nr < rows && nc >= 0 && nc < cols && mines[nr][nc]) {
                    count++;
                }
            }
        }
        return count;
    }

    private GameDto buildDto() {
        CellDto[] cells = new CellDto[rows * cols];
        int flagsCount = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (flagged[r][c]) {
                    flagsCount++;
                }
                cells[r * cols + c] = toMockCellDto(r, c);
            }
        }
        long elapsed = status == GameStatus.IN_PROGRESS
                ? Math.max(0L, System.currentTimeMillis() - startedAtMs)
                : elapsedMillis;
        int score = status == GameStatus.WON ? (int) Math.max(0L, 1000L - elapsed / 1000L) : 0;
        return new GameDto(
                status, difficultyName, rows, cols, totalMines, totalMines - flagsCount,
                elapsed, moves, score, status == GameStatus.WON, cells
        );
    }

    private CellDto toMockCellDto(int r, int c) {
        if (mines[r][c]) {
            if (opened[r][c]) {
                return new CellDto(CellVisualState.EXPLODED, 0);
            }
            if (flagged[r][c] || status == GameStatus.WON) {
                return new CellDto(CellVisualState.FLAGGED, 0);
            }
            if (status == GameStatus.LOST) {
                return new CellDto(CellVisualState.MINE, 0);
            }
            return new CellDto(CellVisualState.HIDDEN, 0);
        }
        if (flagged[r][c]) {
            return new CellDto(status == GameStatus.LOST ? CellVisualState.WRONG_FLAG : CellVisualState.FLAGGED, 0);
        }
        if (opened[r][c]) {
            return new CellDto(CellVisualState.OPENED, countMines(r, c));
        }
        return new CellDto(CellVisualState.HIDDEN, 0);
    }

    private PlayerStatsDto buildStats() {
        return new PlayerStatsDto(
                nickname == null ? "MockUser" : nickname,
                gamesPlayed,
                gamesWon,
                Map.of(),
                hasSaved
        );
    }
}
