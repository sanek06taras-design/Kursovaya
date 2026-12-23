package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.NewGameRequest;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.board.MinePlacementStrategy;
import ru.course.minesweeper.server.model.board.RandomMinePlacement;
import ru.course.minesweeper.server.model.difficulty.Difficulty;
import ru.course.minesweeper.server.model.difficulty.DifficultyFactory;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.net.ClientContext;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Обработчик создания новой игровой партии.
 */
public class NewGameHandler implements RequestHandler<NewGameRequest> {

    private final GameDtoMapper mapper;
    private final Supplier<MinePlacementStrategy> strategySupplier;

    public NewGameHandler(GameDtoMapper mapper) {
        this(mapper, RandomMinePlacement::new);
    }

    public NewGameHandler(GameDtoMapper mapper, Supplier<MinePlacementStrategy> strategySupplier) {
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
        this.strategySupplier = Objects.requireNonNull(strategySupplier, "strategySupplier must not be null");
    }

    @Override
    public Class<NewGameRequest> requestType() {
        return NewGameRequest.class;
    }

    @Override
    public Response handle(NewGameRequest req, ClientContext ctx) {
        HandlerGuards.requireLoggedIn(ctx);
        Difficulty difficulty = DifficultyFactory.create(req.type(), req.rows(), req.cols(), req.mines());
        GameSession session = new GameSession(difficulty, strategySupplier.get());
        ctx.setCurrentSession(session);
        return new GameResponse(mapper.toDto(session));
    }
}
