package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.LogoutRequest;
import ru.course.minesweeper.common.protocol.response.OkResponse;
import ru.course.minesweeper.server.net.ClientContext;

/**
 * Обработчик выхода из профиля.
 */
public class LogoutHandler implements RequestHandler<LogoutRequest> {

    @Override
    public Class<LogoutRequest> requestType() {
        return LogoutRequest.class;
    }

    @Override
    public Response handle(LogoutRequest req, ClientContext ctx) {
        ctx.clear();
        return new OkResponse();
    }
}
