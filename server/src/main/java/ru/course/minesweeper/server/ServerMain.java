package ru.course.minesweeper.server;

import ru.course.minesweeper.server.controller.ChordHandler;
import ru.course.minesweeper.server.controller.GameCompletionListenerFactory;
import ru.course.minesweeper.server.controller.GetStateHandler;
import ru.course.minesweeper.server.controller.LeaderboardHandler;
import ru.course.minesweeper.server.controller.LoadGameHandler;
import ru.course.minesweeper.server.controller.LoginHandler;
import ru.course.minesweeper.server.controller.LogoutHandler;
import ru.course.minesweeper.server.controller.NewGameHandler;
import ru.course.minesweeper.server.controller.OpenCellHandler;
import ru.course.minesweeper.server.controller.ProfileHandler;
import ru.course.minesweeper.server.controller.RequestDispatcher;
import ru.course.minesweeper.server.controller.SaveGameHandler;
import ru.course.minesweeper.server.controller.ToggleFlagHandler;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.board.MinePlacementStrategy;
import ru.course.minesweeper.server.model.board.RandomMinePlacement;
import ru.course.minesweeper.server.net.GameServer;
import ru.course.minesweeper.server.storage.AtomicFileIO;
import ru.course.minesweeper.server.storage.FileLeaderboardRepository;
import ru.course.minesweeper.server.storage.FilePlayerRepository;
import ru.course.minesweeper.server.storage.FileSaveGameRepository;
import ru.course.minesweeper.server.storage.LeaderboardRepository;
import ru.course.minesweeper.server.storage.PlayerRepository;
import ru.course.minesweeper.server.storage.SaveGameRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Точка входа сервера игры «Сапёр» с ручным внедрением зависимостей (DI) через конструкторы.
 */
public final class ServerMain {

    public static final int DEFAULT_PORT = 5555;
    public static final String DEFAULT_DATA_DIR = "./data";

    private ServerMain() {
    }

    /**
     * Собирает граф зависимостей сервера и возвращает готовый {@link RequestDispatcher}.
     *
     * @param dataDir          каталог файлового хранилища
     * @param strategySupplier поставщик стратегии расстановки мин
     * @return диспетчер запросов
     */
    public static RequestDispatcher createDispatcher(
            Path dataDir,
            Supplier<MinePlacementStrategy> strategySupplier
    ) {
        AtomicFileIO fileIO = new AtomicFileIO(new ReentrantLock());
        PlayerRepository playerRepository = new FilePlayerRepository(dataDir, fileIO);
        LeaderboardRepository leaderboardRepository = new FileLeaderboardRepository(dataDir, fileIO);
        SaveGameRepository saveGameRepository = new FileSaveGameRepository(dataDir, fileIO);

        GameDtoMapper mapper = new GameDtoMapper();
        GameCompletionListenerFactory listenerFactory = new GameCompletionListenerFactory(
                playerRepository, leaderboardRepository, saveGameRepository
        );

        return new RequestDispatcher(List.of(
                new LoginHandler(playerRepository, saveGameRepository),
                new LogoutHandler(),
                new ProfileHandler(playerRepository, saveGameRepository),
                new LeaderboardHandler(leaderboardRepository),
                new NewGameHandler(mapper, strategySupplier, listenerFactory),
                new OpenCellHandler(mapper),
                new ToggleFlagHandler(mapper),
                new ChordHandler(mapper),
                new GetStateHandler(mapper),
                new SaveGameHandler(saveGameRepository),
                new LoadGameHandler(saveGameRepository, mapper, strategySupplier, listenerFactory)
        ));
    }

    public static void main(String[] args) throws IOException {
        int port = args.length >= 1 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        Path dataDir = Path.of(args.length >= 2 ? args[1] : DEFAULT_DATA_DIR);

        RequestDispatcher dispatcher = createDispatcher(dataDir, RandomMinePlacement::new);
        GameServer server = new GameServer(port, dispatcher);
        Runtime.getRuntime().addShutdownHook(new Thread(server::close, "minesweeper-shutdown"));
        System.out.println("Minesweeper server listening on port " + port + " (dataDir=" + dataDir.toAbsolutePath() + ")");
        server.startBlocking();
    }
}
