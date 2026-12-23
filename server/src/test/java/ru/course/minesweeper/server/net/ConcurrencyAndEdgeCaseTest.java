package ru.course.minesweeper.server.net;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.GetLeaderboardRequest;
import ru.course.minesweeper.common.protocol.request.GetProfileRequest;
import ru.course.minesweeper.common.protocol.request.LoadGameRequest;
import ru.course.minesweeper.common.protocol.request.LoginRequest;
import ru.course.minesweeper.common.protocol.request.NewGameRequest;
import ru.course.minesweeper.common.protocol.request.OpenCellRequest;
import ru.course.minesweeper.common.protocol.request.SaveGameRequest;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.common.protocol.response.LeaderboardResponse;
import ru.course.minesweeper.common.protocol.response.OkResponse;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;
import ru.course.minesweeper.server.ServerMain;
import ru.course.minesweeper.server.controller.RequestDispatcher;
import ru.course.minesweeper.server.model.board.MinePlacementStrategy;
import ru.course.minesweeper.server.model.board.Position;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Стресс-тест многопоточности (несколько одновременных клиентов) и проверка граничных случаев протокола и хранилища.
 */
class ConcurrencyAndEdgeCaseTest {

    @TempDir
    Path tempDir;

    @Test
    void concurrentClientsPersistProfilesLeaderboardAndSavesWithoutCorruption() throws Exception {
        Set<Position> beginnerMines = Set.of(
                new Position(8, 0), new Position(8, 1), new Position(8, 2), new Position(8, 3),
                new Position(8, 4), new Position(8, 5), new Position(8, 6), new Position(8, 7),
                new Position(8, 8), new Position(7, 8)
        );
        MinePlacementStrategy deterministic = (r, c, m, safe) -> beginnerMines;
        RequestDispatcher dispatcher = ServerMain.createDispatcher(tempDir, () -> deterministic);

        int clients = 8;
        try (GameServer server = new GameServer(0, dispatcher)) {
            server.startAsync();
            int port = server.getLocalPort();

            ExecutorService pool = Executors.newFixedThreadPool(clients);
            try {
                List<Callable<Void>> tasks = new ArrayList<>();
                for (int i = 0; i < clients; i++) {
                    final String nick = "Игрок_" + i;
                    tasks.add(() -> {
                        try (Socket s = new Socket("127.0.0.1", port)) {
                            ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
                            out.flush();
                            ObjectInputStream in = new ObjectInputStream(s.getInputStream());
                            in.setObjectInputFilter(SerializationFilters.protocolFilter());

                            assertInstanceOf(ProfileResponse.class, send(out, in, new LoginRequest(nick)));
                            assertInstanceOf(GameResponse.class, send(out, in, new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0)));
                            // Победа в один клик (каскад от (0,0))
                            GameResponse won = assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(0, 0)));
                            assertEquals(GameStatus.WON, won.game().status());

                            // Новая игра и сохранение в процессе
                            assertInstanceOf(GameResponse.class, send(out, in, new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0)));
                            assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(7, 0)));
                            assertInstanceOf(OkResponse.class, send(out, in, new SaveGameRequest()));
                            assertInstanceOf(GameResponse.class, send(out, in, new LoadGameRequest()));

                            ProfileResponse prof = assertInstanceOf(ProfileResponse.class, send(out, in, new GetProfileRequest()));
                            assertEquals(1, prof.stats().gamesWon());
                            assertTrue(prof.stats().hasSavedGame());
                        }
                        return null;
                    });
                }

                List<Future<Void>> futures = pool.invokeAll(tasks, 15, TimeUnit.SECONDS);
                for (Future<Void> f : futures) {
                    f.get();
                }
            } finally {
                pool.shutdownNow();
            }

            // Проверяем, что все файлы созданы и лидерборд содержит все 8 записей без потерь
            for (int i = 0; i < clients; i++) {
                assertTrue(Files.exists(tempDir.resolve("players").resolve("Игрок_" + i + ".ser")));
                assertTrue(Files.exists(tempDir.resolve("saves").resolve("Игрок_" + i + ".ser")));
            }
            assertTrue(Files.exists(tempDir.resolve("leaderboard.ser")));

            try (Socket s = new Socket("127.0.0.1", port)) {
                ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s.getInputStream());
                in.setObjectInputFilter(SerializationFilters.protocolFilter());

                assertInstanceOf(ProfileResponse.class, send(out, in, new LoginRequest("Auditor_1")));
                LeaderboardResponse lb = assertInstanceOf(
                        LeaderboardResponse.class,
                        send(out, in, new GetLeaderboardRequest(DifficultyType.BEGINNER))
                );
                assertEquals(clients, lb.entries().size());
            }
        }
    }

    @Test
    void edgeCaseErrorsForSaveAndInvalidDifficultyAndFinishedGame() throws Exception {
        Set<Position> customMines = Set.of(new Position(4, 4));
        RequestDispatcher dispatcher = ServerMain.createDispatcher(tempDir, () -> (r, c, m, safe) -> customMines);

        try (GameServer server = new GameServer(0, dispatcher)) {
            server.startAsync();
            int port = server.getLocalPort();

            try (Socket s = new Socket("127.0.0.1", port)) {
                ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s.getInputStream());
                in.setObjectInputFilter(SerializationFilters.protocolFilter());

                assertInstanceOf(ProfileResponse.class, send(out, in, new LoginRequest("EdgeUser")));

                // Невалидная пользовательская сложность -> INVALID_DIFFICULTY
                ErrorResponse badDiff = assertInstanceOf(
                        ErrorResponse.class,
                        send(out, in, new NewGameRequest(DifficultyType.CUSTOM, 5, 5, 17))
                );
                assertEquals(ErrorCode.INVALID_DIFFICULTY, badDiff.code());

                // Валидная кастомная игра, но ещё NOT_STARTED -> Save запрещён (INVALID_MOVE)
                assertInstanceOf(GameResponse.class, send(out, in, new NewGameRequest(DifficultyType.CUSTOM, 5, 5, 1)));
                ErrorResponse saveBeforeStart = assertInstanceOf(ErrorResponse.class, send(out, in, new SaveGameRequest()));
                assertEquals(ErrorCode.INVALID_MOVE, saveBeforeStart.code());

                // Координаты вне поля -> INVALID_MOVE
                ErrorResponse oob = assertInstanceOf(ErrorResponse.class, send(out, in, new OpenCellRequest(10, 10)));
                assertEquals(ErrorCode.INVALID_MOVE, oob.code());

                // Завершаем партию победой -> последующий ход даёт GAME_FINISHED, а Save даёт INVALID_MOVE
                GameResponse won = assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(0, 0)));
                assertEquals(GameStatus.WON, won.game().status());

                ErrorResponse moveAfterWin = assertInstanceOf(ErrorResponse.class, send(out, in, new OpenCellRequest(1, 1)));
                assertEquals(ErrorCode.GAME_FINISHED, moveAfterWin.code());

                ErrorResponse saveAfterWin = assertInstanceOf(ErrorResponse.class, send(out, in, new SaveGameRequest()));
                assertEquals(ErrorCode.INVALID_MOVE, saveAfterWin.code());
            }
        }
    }

    private Response send(ObjectOutputStream out, ObjectInputStream in, Request request) throws Exception {
        out.writeObject(request);
        out.reset();
        out.flush();
        return (Response) in.readObject();
    }
}
