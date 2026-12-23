package ru.course.minesweeper.server.model.exception;

import ru.course.minesweeper.common.protocol.ErrorCode;

/**
 * Исключение при попытке выполнить ход в уже завершённой партии.
 */
public class GameFinishedException extends GameException {

    public GameFinishedException(String message) {
        super(ErrorCode.GAME_FINISHED, message);
    }
}
