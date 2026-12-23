package ru.course.minesweeper.server.net;

import org.junit.jupiter.api.Test;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.ChordRequest;
import ru.course.minesweeper.common.protocol.request.GetStateRequest;
import ru.course.minesweeper.common.protocol.request.LoginRequest;
import ru.course.minesweeper.common.protocol.request.LogoutRequest;
import ru.course.minesweeper.common.protocol.request.NewGameRequest;
import ru.course.minesweeper.common.protocol.request.OpenCellRequest;
import ru.course.minesweeper.common.protocol.request.ToggleFlagRequest;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.common.protocol.response.OkResponse;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;
import ru.course.minesweeper.server.controller.ChordHandler;
import ru.course.minesweeper.server.controller.GetStateHandler;
import ru.course.minesweeper.server.controller.LoginHandler;
import ru.course.minesweeper.server.controller.LogoutHandler;
import ru.course.minesweeper.server.controller.NewGameHandler;
import ru.course.minesweeper.server.controller.OpenCellHandler;
import ru.course.minesweeper.server.controller.RequestDispatcher;
import ru.course.minesweeper.server.controller.ToggleFlagHandler;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.board.RandomMinePlacement;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ServerIntegrationTest {

    @Test
    void fullTcpProtocolFlowAndErrorHandling() throws Exception {
        GameDtoMapper mapper = new GameDtoMapper();
        RequestDispatcher dispatcher = new RequestDispatcher(List.of(
                new LoginHandler(),
                new LogoutHandler(),
                new NewGameHandler(mapper, () -> new RandomMinePlacement(new Random(7L))),
                new OpenCellHandler(mapper),
                new ToggleFlagHandler(mapper),
                new ChordHandler(mapper),
                new GetStateHandler(mapper)
        ));

        try (GameServer server = new GameServer(0, dispatcher)) {
            server.startAsync();
            int port = server.getLocalPort();

            try (Socket socket = new Socket("127.0.0.1", port)) {
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
                in.setObjectInputFilter(SerializationFilters.protocolFilter());

                // 1. OpenCell без логина -> NOT_LOGGED_IN
                Response unauth = send(out, in, new OpenCellRequest(0, 0));
                ErrorResponse errUnauth = assertInstanceOf(ErrorResponse.class, unauth);
                assertEquals(ErrorCode.NOT_LOGGED_IN, errUnauth.code());

                // 2. Невалидный ник -> INVALID_NICKNAME
                Response badNick = send(out, in, new LoginRequest("../bad"));
                ErrorResponse errNick = assertInstanceOf(ErrorResponse.class, badNick);
                assertEquals(ErrorCode.INVALID_NICKNAME, errNick.code());

                // 3. Валидный логин -> ProfileResponse
                Response loginResp = send(out, in, new LoginRequest("Player_1"));
                ProfileResponse profile = assertInstanceOf(ProfileResponse.class, loginResp);
                assertEquals("Player_1", profile.stats().nickname());

                // 4. OpenCell до NewGame -> NO_ACTIVE_GAME
                Response noGame = send(out, in, new OpenCellRequest(0, 0));
                assertEquals(ErrorCode.NO_ACTIVE_GAME, assertInstanceOf(ErrorResponse.class, noGame).code());

                // 5. NewGame -> OpenCell -> ToggleFlag -> GetState
                GameResponse created = assertInstanceOf(
                        GameResponse.class,
                        send(out, in, new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0))
                );
                assertEquals(GameStatus.NOT_STARTED, created.game().status());

                GameResponse opened = assertInstanceOf(
                        GameResponse.class,
                        send(out, in, new OpenCellRequest(4, 4))
                );
                assertEquals(GameStatus.IN_PROGRESS, opened.game().status());
                assertEquals(CellVisualState.OPENED, opened.game().cellAt(4, 4).state());

                // Проверка: в DTO нет мин во время игры
                for (CellDto cell : opened.game().cells()) {
                    assertNotEquals(CellVisualState.MINE, cell.state());
                    assertNotEquals(CellVisualState.EXPLODED, cell.state());
                    assertNotEquals(CellVisualState.WRONG_FLAG, cell.state());
                }

                // Найти первую закрытую клетку и поставить флаг
                int flagRow = -1;
                int flagCol = -1;
                outer:
                for (int r = 0; r < opened.game().rows(); r++) {
                    for (int c = 0; c < opened.game().cols(); c++) {
                        if (opened.game().cellAt(r, c).state() == CellVisualState.HIDDEN) {
                            flagRow = r;
                            flagCol = c;
                            break outer;
                        }
                    }
                }
                GameResponse flagged = assertInstanceOf(
                        GameResponse.class,
                        send(out, in, new ToggleFlagRequest(flagRow, flagCol))
                );
                assertEquals(CellVisualState.FLAGGED, flagged.game().cellAt(flagRow, flagCol).state());
                assertEquals(9, flagged.game().minesLeft());

                GameResponse state = assertInstanceOf(
                        GameResponse.class,
                        send(out, in, new GetStateRequest())
                );
                assertEquals(flagged.game().minesLeft(), state.game().minesLeft());
                assertEquals(CellVisualState.FLAGGED, state.game().cellAt(flagRow, flagCol).state());

                // 6. Logout -> OkResponse
                assertInstanceOf(OkResponse.class, send(out, in, new LogoutRequest()));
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
