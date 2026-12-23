package ru.course.minesweeper.server;

import ru.course.minesweeper.server.controller.ChordHandler;
import ru.course.minesweeper.server.controller.GetStateHandler;
import ru.course.minesweeper.server.controller.LoginHandler;
import ru.course.minesweeper.server.controller.LogoutHandler;
import ru.course.minesweeper.server.controller.NewGameHandler;
import ru.course.minesweeper.server.controller.OpenCellHandler;
import ru.course.minesweeper.server.controller.RequestDispatcher;
import ru.course.minesweeper.server.controller.ToggleFlagHandler;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.net.GameServer;

import java.io.IOException;
import java.util.List;

/**
 * Точка входа сервера игры «Сапёр». Аргументы: {@code [port]} (по умолчанию 5555) и {@code [dataDir]} (по умолчанию ./data).
 */
public final class ServerMain {

    public static final int DEFAULT_PORT = 5555;
    public static final String DEFAULT_DATA_DIR = "./data";

    private ServerMain() {
    }

    public static void main(String[] args) throws IOException {
        int port = args.length >= 1 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        String dataDir = args.length >= 2 ? args[1] : DEFAULT_DATA_DIR;

        GameDtoMapper mapper = new GameDtoMapper();
        RequestDispatcher dispatcher = new RequestDispatcher(List.of(
                new LoginHandler(),
                new LogoutHandler(),
                new NewGameHandler(mapper),
                new OpenCellHandler(mapper),
                new ToggleFlagHandler(mapper),
                new ChordHandler(mapper),
                new GetStateHandler(mapper)
        ));

        GameServer server = new GameServer(port, dispatcher);
        Runtime.getRuntime().addShutdownHook(new Thread(server::close, "minesweeper-shutdown"));
        System.out.println("Minesweeper server listening on port " + port + " (dataDir=" + dataDir + ")");
        server.startBlocking();
    }
}
