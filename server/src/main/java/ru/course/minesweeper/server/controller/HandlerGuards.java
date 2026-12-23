package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.server.model.exception.GameException;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.net.ClientContext;

/**
 * Вспомогательные проверки авторизации и активной игровой сессии для обработчиков.
 */
final class HandlerGuards {

    private HandlerGuards() {
    }

    static void requireLoggedIn(ClientContext ctx) {
        if (!ctx.isLoggedIn()) {
            throw new GameException(ErrorCode.NOT_LOGGED_IN, "Необходимо выполнить вход");
        }
    }

    static GameSession requireActiveSession(ClientContext ctx) {
        requireLoggedIn(ctx);
        GameSession session = ctx.getCurrentSession();
        if (session == null) {
            throw new GameException(ErrorCode.NO_ACTIVE_GAME, "Нет активной игровой партии");
        }
        return session;
    }
}
