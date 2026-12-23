package ru.course.minesweeper.common.protocol.response;

import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Response;

import java.io.Serial;
import java.util.Objects;

/**
 * Ответ с кодом и описанием ошибки.
 */
public record ErrorResponse(ErrorCode code, String message) implements Response {
    @Serial
    private static final long serialVersionUID = 1L;

    public ErrorResponse {
        Objects.requireNonNull(code, "code must not be null");
        message = message == null ? "" : message;
    }
}
