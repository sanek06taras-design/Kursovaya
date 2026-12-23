package ru.course.minesweeper.server.model.exception;

import ru.course.minesweeper.common.protocol.ErrorCode;

import java.util.Objects;

/**
 * Базовое исключение игровой логики с кодом ошибки протокола.
 */
public class GameException extends RuntimeException {

    private final ErrorCode errorCode;

    public GameException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
