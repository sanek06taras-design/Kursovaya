package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос актуального состояния текущей игры.
 */
public record GetStateRequest() implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
