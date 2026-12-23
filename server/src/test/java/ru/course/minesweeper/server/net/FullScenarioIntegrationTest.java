package ru.course.minesweeper.server.net;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.ChordRequest;
import ru.course.minesweeper.common.protocol.request.GetLeaderboardRequest;
import ru.course.minesweeper.common.protocol.request.GetProfileRequest;
import ru.course.minesweeper.common.protocol.request.LoadGameRequest;
import ru.course.minesweeper.common.protocol.request.LoginRequest;
import ru.course.minesweeper.common.protocol.request.NewGameRequest;
import ru.course.minesweeper.common.protocol.request.OpenCellRequest;
import ru.course.minesweeper.common.protocol.request.SaveGameRequest;
import ru.course.minesweeper.common.protocol.request.ToggleFlagRequest;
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
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Сквозной интеграционный тест полного сценария из этапа 6:
 * Login -> NewGame -> open/flag/chord -> победа (рекорд) -> поражение -> Save -> переподключение -> Load -> рекорды -> профиль.
 */
class FullScenarioIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void fullEndToEndScenario() throws Exception {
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

            GameDto savedSnapshotDto;

            // Соединение 1: победа (рекорд) -> поражение -> новая игра + Save
            try (Socket s1 = new Socket("127.0.0.1", port)) {
                ObjectOutputStream out = new ObjectOutputStream(s1.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s1.getInputStream());
                in.setObjectInputFilter(SerializationFilters.protocolFilter());

                // 1. Login
                ProfileResponse login = assertInstanceOf(ProfileResponse.class, send(out, in, new LoginRequest("Champion_1")));
                assertEquals("Champion_1", login.stats().nickname());

                // 2. NewGame (Beginner) -> open (7,0) -> flag (8,0) + flag (8,1) -> chord (7,0) -> open (0,0) -> победа (рекорд)
                assertInstanceOf(GameResponse.class, send(out, in, new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0)));
                assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(7, 0)));
                assertInstanceOf(GameResponse.class, send(out, in, new ToggleFlagRequest(8, 0)));
                assertInstanceOf(GameResponse.class, send(out, in, new ToggleFlagRequest(8, 1)));
                GameResponse afterChord = assertInstanceOf(GameResponse.class, send(out, in, new ChordRequest(7, 0)));
                assertEquals(CellVisualState.OPENED, afterChord.game().cellAt(6, 0).state());

                // Если каскад от chord уже открыл всё поле — победа, иначе открываем (0,0)
                GameDto winDto = afterChord.game();
                if (winDto.status() != GameStatus.WON) {
                    winDto = assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(0, 0))).game();
                }
                assertEquals(GameStatus.WON, winDto.status());
                assertTrue(winDto.score() > 0);
                assertTrue(winDto.newRecord());

                // 3. NewGame -> open (7,0) -> open mine (8,0) -> поражение
                assertInstanceOf(GameResponse.class, send(out, in, new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0)));
                assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(7, 0)));
                GameResponse lostResp = assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(8, 0)));
                assertEquals(GameStatus.LOST, lostResp.game().status());
                assertEquals(CellVisualState.EXPLODED, lostResp.game().cellAt(8, 0).state());
                assertEquals(CellVisualState.MINE, lostResp.game().cellAt(8, 1).state());

                // 4. NewGame -> open (7,0) -> flag (8,0) -> Save
                assertInstanceOf(GameResponse.class, send(out, in, new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0)));
                assertInstanceOf(GameResponse.class, send(out, in, new OpenCellRequest(7, 0)));
                savedSnapshotDto = assertInstanceOf(GameResponse.class, send(out, in, new ToggleFlagRequest(8, 0))).game();
                assertInstanceOf(OkResponse.class, send(out, in, new SaveGameRequest()));
            }

            // Соединение 2 (переподключение): Login -> Load -> рекорды -> профиль
            try (Socket s2 = new Socket("127.0.0.1", port)) {
                ObjectOutputStream out = new ObjectOutputStream(s2.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s2.getInputStream());
                in.setObjectInputFilter(SerializationFilters.protocolFilter());

                ProfileResponse relogin = assertInstanceOf(ProfileResponse.class, send(out, in, new LoginRequest("Champion_1")));
                assertTrue(relogin.stats().hasSavedGame());

                GameResponse loaded = assertInstanceOf(GameResponse.class, send(out, in, new LoadGameRequest()));
                assertEquals(GameStatus.IN_PROGRESS, loaded.game().status());
                assertTrue(Arrays.equals(savedSnapshotDto.cells(), loaded.game().cells()));

                LeaderboardResponse lb = assertInstanceOf(
                        LeaderboardResponse.class,
                        send(out, in, new GetLeaderboardRequest(DifficultyType.BEGINNER))
                );
                assertEquals(1, lb.entries().size());
                assertEquals("Champion_1", lb.entries().get(0).nickname());

                ProfileResponse profile = assertInstanceOf(ProfileResponse.class, send(out, in, new GetProfileRequest()));
                assertEquals(2, profile.stats().gamesPlayed());
                assertEquals(1, profile.stats().gamesWon());
                assertTrue(profile.stats().hasSavedGame());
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
