package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.ToggleFlagRequest;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.net.ClientContext;

import java.util.Objects;

/**
 * Обработчик установки/снятия флага.
 */
public class ToggleFlagHandler implements RequestHandler<ToggleFlagRequest> {

    private final GameDtoMapper mapper;

    public ToggleFlagHandler(GameDtoMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Override
    public Class<ToggleFlagRequest> requestType() {
        return ToggleFlagRequest.class;
    }

    @Override
    public Response handle(ToggleFlagRequest req, ClientContext ctx) {
        GameSession session = HandlerGuards.requireActiveSession(ctx);
        session.toggleFlag(req.row(), req.col());
        return new GameResponse(mapper.toDto(session));
    }
}
