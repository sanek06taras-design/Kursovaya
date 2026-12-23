package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.SaveGameRequest;
import ru.course.minesweeper.common.protocol.response.OkResponse;
import ru.course.minesweeper.server.model.exception.GameException;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.net.ClientContext;
import ru.course.minesweeper.server.storage.SaveGameRepository;

import java.util.Objects;

/**
 * Обработчик сохранения текущей активной партии (только в статусе IN_PROGRESS).
 */
public class SaveGameHandler implements RequestHandler<SaveGameRequest> {

    private final SaveGameRepository saveGameRepository;

    public SaveGameHandler(SaveGameRepository saveGameRepository) {
        this.saveGameRepository = Objects.requireNonNull(saveGameRepository, "saveGameRepository must not be null");
    }

    @Override
    public Class<SaveGameRequest> requestType() {
        return SaveGameRequest.class;
    }

    @Override
    public Response handle(SaveGameRequest req, ClientContext ctx) {
        GameSession session = HandlerGuards.requireActiveSession(ctx);
        if (session.getStatus() != GameStatus.IN_PROGRESS) {
            throw new GameException(ErrorCode.INVALID_MOVE, "Сохранять можно только начатую незавершённую партию");
        }
        saveGameRepository.save(ctx.getNickname(), session.snapshot());
        return new OkResponse();
    }
}
