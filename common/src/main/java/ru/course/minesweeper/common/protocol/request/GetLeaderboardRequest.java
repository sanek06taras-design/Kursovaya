package ru.course.minesweeper.common.protocol.request;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.Request;

import java.io.Serial;

/**
 * Запрос таблицы рекордов для выбранной сложности.
 */
public record GetLeaderboardRequest(DifficultyType type) implements Request {
    @Serial
    private static final long serialVersionUID = 1L;
}
