package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.ChordRequest;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.net.ClientContext;

import java.util.Objects;

/**
 * Обработчик аккордного открытия (chord).
 */
public class ChordHandler implements RequestHandler<ChordRequest> {

    private final GameDtoMapper mapper;

    public ChordHandler(GameDtoMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Override
    public Class<ChordRequest> requestType() {
        return ChordRequest.class;
    }

    @Override
    public Response handle(ChordRequest req, ClientContext ctx) {
        GameSession session = HandlerGuards.requireActiveSession(ctx);
        session.chord(req.row(), req.col());
        return new GameResponse(mapper.toDto(session));
    }
}
