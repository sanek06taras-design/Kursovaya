package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос статистики профиля текущего игрока.
 */
public record GetProfileRequest() implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
