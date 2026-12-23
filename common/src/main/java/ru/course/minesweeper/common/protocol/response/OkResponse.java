package ru.course.minesweeper.common.protocol.response;

import ru.course.minesweeper.common.protocol.Response;

import java.io.Serial;

/**
 * Ответ успешного выполнения операции без полезной нагрузки.
 */
public record OkResponse() implements Response {
    @Serial
    private static final long serialVersionUID = 1L;
}
