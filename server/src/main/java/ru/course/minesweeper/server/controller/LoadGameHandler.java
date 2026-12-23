package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.LoadGameRequest;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.board.MinePlacementStrategy;
import ru.course.minesweeper.server.model.board.RandomMinePlacement;
import ru.course.minesweeper.server.model.exception.GameException;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.model.game.GameSnapshot;
import ru.course.minesweeper.server.net.ClientContext;
import ru.course.minesweeper.server.storage.SaveGameRepository;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Обработчик загрузки сохранённой партии игрока.
 */
public class LoadGameHandler implements RequestHandler<LoadGameRequest> {

    private final SaveGameRepository saveGameRepository;
    private final GameDtoMapper mapper;
    private final Supplier<MinePlacementStrategy> strategySupplier;
    private final GameCompletionListenerFactory listenerFactory;

    public LoadGameHandler(
            SaveGameRepository saveGameRepository,
            GameDtoMapper mapper,
            Supplier<MinePlacementStrategy> strategySupplier,
            GameCompletionListenerFactory listenerFactory
    ) {
        this.saveGameRepository = Objects.requireNonNull(saveGameRepository, "saveGameRepository must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
        this.strategySupplier = Objects.requireNonNull(strategySupplier, "strategySupplier must not be null");
        this.listenerFactory = Objects.requireNonNull(listenerFactory, "listenerFactory must not be null");
    }

    public LoadGameHandler(
            SaveGameRepository saveGameRepository,
            GameDtoMapper mapper,
            GameCompletionListenerFactory listenerFactory
    ) {
        this(saveGameRepository, mapper, RandomMinePlacement::new, listenerFactory);
    }

    @Override
    public Class<LoadGameRequest> requestType() {
        return LoadGameRequest.class;
    }

    @Override
    public Response handle(LoadGameRequest req, ClientContext ctx) {
        HandlerGuards.requireLoggedIn(ctx);
        GameSnapshot snapshot = saveGameRepository.load(ctx.getNickname())
                .orElseThrow(() -> new GameException(ErrorCode.NO_SAVED_GAME, "Сохранённая партия не найдена"));
        GameSession restored = GameSession.restore(
                snapshot,
                strategySupplier.get(),
                listenerFactory.createFor(ctx)
        );
        ctx.setCurrentSession(restored);
        return new GameResponse(mapper.toDto(restored));
    }
}
