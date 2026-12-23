package ru.course.minesweeper.server.model.exception;

import ru.course.minesweeper.common.protocol.ErrorCode;

/**
 * Исключение при некорректном ходе (например, координаты вне поля).
 */
public class InvalidMoveException extends GameException {

    public InvalidMoveException(String message) {
        super(ErrorCode.INVALID_MOVE, message);
    }
}
