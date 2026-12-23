package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.GetStateRequest;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.net.ClientContext;

import java.util.Objects;

/**
 * Обработчик запроса актуального состояния текущей игры.
 */
public class GetStateHandler implements RequestHandler<GetStateRequest> {

    private final GameDtoMapper mapper;

    public GetStateHandler(GameDtoMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Override
    public Class<GetStateRequest> requestType() {
        return GetStateRequest.class;
    }

    @Override
    public Response handle(GetStateRequest req, ClientContext ctx) {
        GameSession session = HandlerGuards.requireActiveSession(ctx);
        return new GameResponse(mapper.toDto(session));
    }
}
