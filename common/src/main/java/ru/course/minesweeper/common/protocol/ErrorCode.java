package ru.course.minesweeper.common.protocol;

/**
 * Коды ошибок протокола обмена.
 */
public enum ErrorCode {
    INVALID_NICKNAME,
    NOT_LOGGED_IN,
    NO_ACTIVE_GAME,
    INVALID_MOVE,
    GAME_FINISHED,
    INVALID_DIFFICULTY,
    NO_SAVED_GAME,
    STORAGE_ERROR,
    INTERNAL
}
