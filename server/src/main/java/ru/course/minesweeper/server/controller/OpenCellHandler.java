package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.OpenCellRequest;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.net.ClientContext;

import java.util.Objects;

/**
 * Обработчик открытия клетки.
 */
public class OpenCellHandler implements RequestHandler<OpenCellRequest> {

    private final GameDtoMapper mapper;

    public OpenCellHandler(GameDtoMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Override
    public Class<OpenCellRequest> requestType() {
        return OpenCellRequest.class;
    }

    @Override
    public Response handle(OpenCellRequest req, ClientContext ctx) {
        GameSession session = HandlerGuards.requireActiveSession(ctx);
        session.openCell(req.row(), req.col());
        return new GameResponse(mapper.toDto(session));
    }
}
