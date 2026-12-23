package ru.course.minesweeper.server.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.common.dto.LeaderboardEntryDto;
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
import ru.course.minesweeper.common.protocol.request.ToggleFlagRequest;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.common.protocol.response.LeaderboardResponse;
import ru.course.minesweeper.common.protocol.response.OkResponse;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;
import ru.course.minesweeper.server.ServerMain;
import ru.course.minesweeper.server.controller.RequestDispatcher;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.board.MinePlacementStrategy;
import ru.course.minesweeper.server.model.board.Position;
import ru.course.minesweeper.server.model.difficulty.BeginnerDifficulty;
import ru.course.minesweeper.server.model.difficulty.CustomDifficulty;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.model.game.GameSnapshot;
import ru.course.minesweeper.server.model.leaderboard.Leaderboard;
import ru.course.minesweeper.server.model.leaderboard.LeaderboardEntry;
import ru.course.minesweeper.server.model.player.PlayerProfile;
import ru.course.minesweeper.server.net.GameServer;
import ru.course.minesweeper.server.net.SerializationFilters;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageAndPersistenceTest {

    @TempDir
    Path tempDir;

    @Test
    void profileAndLeaderboardPersistWithSortingAndTop10Limit() {
        AtomicFileIO fileIO = new AtomicFileIO(new ReentrantLock());
        FilePlayerRepository playerRepo = new FilePlayerRepository(tempDir, fileIO);
        FileLeaderboardRepository lbRepo = new FileLeaderboardRepository(tempDir, fileIO);

        PlayerProfile profile = new PlayerProfile("Игрок_1");
        BeginnerDifficulty beginner = new BeginnerDifficulty();
        assertTrue(profile.recordGame(beginner, true, 15_000L));
        assertFalse(profile.recordGame(beginner, true, 20_000L));
        assertTrue(profile.recordGame(beginner, true, 10_000L));
        playerRepo.save(profile);

        PlayerProfile loaded = playerRepo.findByNickname("Игрок_1").orElseThrow();
        assertEquals(3, loaded.getGamesPlayed());
        assertEquals(3, loaded.getGamesWon());
        assertEquals(10_000L, loaded.getBestTimes().get(DifficultyType.BEGINNER));

        Leaderboard lb = new Leaderboard();
        // Custom не попадает в рейтинг
        assertFalse(lb.add(new CustomDifficulty(5, 5, 1), new LeaderboardEntry("custom", 999, 1000L, 1L)));

        // Добавляем 12 записей с разными очками и временем
        for (int i = 0; i < 12; i++) {
            lb.add(beginner, new LeaderboardEntry("user_" + i, 500 + i * 10, 50_000L - i * 1000L, i));
        }
        // При одинаковых очках меньшее время выше
        lb.add(beginner, new LeaderboardEntry("fast_tie", 610, 10_000L, 100L));
        lbRepo.save(lb);

        Leaderboard reloaded = lbRepo.load();
        List<LeaderboardEntryDto> top = reloaded.toDtoList(DifficultyType.BEGINNER);
        assertEquals(10, top.size());
        assertEquals("fast_tie", top.get(0).nickname());
        assertEquals(610, top.get(0).score());
        assertEquals("user_11", top.get(1).nickname());
        assertEquals(610, top.get(1).score());
        assertEquals(1, top.get(0).rank());
        assertEquals(10, top.get(9).rank());
    }

    @Test
    void snapshotAndRestoreProduceIdenticalGameDto() {
        MinePlacementStrategy fixed = (r, c, m, safe) -> Set.of(new Position(0, 4), new Position(4, 4));
        GameSession original = new GameSession(new CustomDifficulty(5, 5, 2), fixed);
        original.openCell(1, 3);
        original.toggleFlag(0, 4);

        GameDtoMapper mapper = new GameDtoMapper();
        GameDto before = mapper.toDto(original);

        GameSnapshot snapshot = original.snapshot();
        GameSession restored = GameSession.restore(snapshot, fixed, null);
        GameDto after = mapper.toDto(restored);

        assertEquals(before.status(), after.status());
        assertEquals(before.rows(), after.rows());
        assertEquals(before.cols(), after.cols());
        assertEquals(before.totalMines(), after.totalMines());
        assertEquals(before.minesLeft(), after.minesLeft());
        assertEquals(before.moves(), after.moves());
        assertTrue(Arrays.equals(before.cells(), after.cells()));
    }

    @Test
    void deterministicWinUpdatesLeaderboardAndProfileAndSaveReconnectLoadWorks() throws Exception {
        // 10 мин для Beginner (9x9) в нижней строке и (7,8), чтобы клик в (0,0) открыл почти всё каскадом,
        // а клик в (7,7) — числовую клетку — держал игру в IN_PROGRESS для сохранения.
        Set<Position> beginnerMines = Set.of(
                new Position(8, 0), new Position(8, 1), new Position(8, 2), new Position(8, 3),
                new Position(8, 4), new Position(8, 5), new Position(8, 6), new Position(8, 7),
                new Position(8, 8), new Position(7, 8)
        );
        MinePlacementStrategy deterministic = (r, c, m, safe) -> beginnerMines;

        RequestDispatcher dispatcher = ServerMain.createDispatcher(tempDir, () -> deterministic);

        try (GameServer server = new GameServer(0, dispatcher)) {
            server.startAsync();
            int port = server.getLocalPort();

            GameDto savedState;
            // Соединение 1: Login -> Load (NO_SAVED_GAME) -> NewGame -> OpenCell (число) -> ToggleFlag -> Save
            try (Socket s1 = new Socket("127.0.0.1", port)) {
                ObjectOutputStream out = new ObjectOutputStream(s1.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s1.getInputStream());
                in.setObjectInputFilter(SerializationFilters.protocolFilter());

                ProfileResponse login1 = assertInstanceOf(ProfileResponse.class, send(out, in, new LoginRequest("Alex_77")));
                assertFalse(login1.stats().hasSavedGame());

                ErrorResponse noSave = assertInstanceOf(ErrorResponse.class, send(out, in, new LoadGameRequest()));
                assertEquals(ErrorCode.NO_SAVED_GAME, noSave.code());

                assertInstanceOf(GameResponse.class, send(out, in, new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0)));
                // Открываем (7,0) — рядом мины (8,0) и (8,1), число 2 -> игра IN_PROGRESS
                GameResponse open1 = assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(7, 0)));
                assertEquals(GameStatus.IN_PROGRESS, open1.game().status());

                GameResponse flag1 = assertInstanceOf(GameResponse.class, send(out, in, new ToggleFlagRequest(8, 0)));
                savedState = flag1.game();

                assertInstanceOf(OkResponse.class, send(out, in, new SaveGameRequest()));
            }

            // Соединение 2: Login (hasSavedGame=true) -> Load -> то же поле -> завершаем победой -> проверяем лидерборд, профиль и удаление сохранения
            try (Socket s2 = new Socket("127.0.0.1", port)) {
                ObjectOutputStream out = new ObjectOutputStream(s2.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s2.getInputStream());
                in.setObjectInputFilter(SerializationFilters.protocolFilter());

                ProfileResponse login2 = assertInstanceOf(ProfileResponse.class, send(out, in, new LoginRequest("Alex_77")));
                assertTrue(login2.stats().hasSavedGame());

                GameResponse loaded = assertInstanceOf(GameResponse.class, send(out, in, new LoadGameRequest()));
                assertEquals(savedState.status(), loaded.game().status());
                assertEquals(savedState.minesLeft(), loaded.game().minesLeft());
                assertTrue(Arrays.equals(savedState.cells(), loaded.game().cells()));

                // Клик на (0,0) откроет каскадом все оставшиеся безопасные клетки и приведёт к победе
                GameResponse won = assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(0, 0)));
                assertEquals(GameStatus.WON, won.game().status());
                assertTrue(won.game().score() > 0);
                assertTrue(won.game().newRecord());

                ProfileResponse profile = assertInstanceOf(ProfileResponse.class, send(out, in, new GetProfileRequest()));
                assertEquals(1, profile.stats().gamesPlayed());
                assertEquals(1, profile.stats().gamesWon());
                assertFalse(profile.stats().hasSavedGame(), "Save file must be deleted after finishing loaded game");
                assertTrue(profile.stats().bestTimeMillis().containsKey(DifficultyType.BEGINNER));

                LeaderboardResponse lbResp = assertInstanceOf(
                        LeaderboardResponse.class,
                        send(out, in, new GetLeaderboardRequest(DifficultyType.BEGINNER))
                );
                assertEquals(1, lbResp.entries().size());
                assertEquals("Alex_77", lbResp.entries().get(0).nickname());
                assertEquals(won.game().score(), lbResp.entries().get(0).score());
            }
        }
    }

    @Test
    void pathTraversalIsBlocked() {
        AtomicFileIO fileIO = new AtomicFileIO(new ReentrantLock());
        assertThrows(RuntimeException.class, () -> fileIO.resolveSafe(tempDir, "../escape.ser"));
        assertThrows(RuntimeException.class, () -> NicknameValidator.validate("../admin"));
        assertThrows(RuntimeException.class, () -> NicknameValidator.validate("ab"));
        assertThrows(RuntimeException.class, () -> NicknameValidator.validate("a".repeat(17)));
    }

    private Response send(ObjectOutputStream out, ObjectInputStream in, Request request) throws Exception {
        out.writeObject(request);
        out.reset();
        out.flush();
        return (Response) in.readObject();
    }
}
