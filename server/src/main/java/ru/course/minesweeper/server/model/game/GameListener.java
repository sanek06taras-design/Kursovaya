package ru.course.minesweeper.server.model.game;

/**
 * Слушатель завершения игровой партии.
 */
@FunctionalInterface
public interface GameListener {

    /**
     * Вызывается при переходе партии в статус WON или LOST.
     *
     * @param session завершённая игровая сессия
     */
    void onGameFinished(GameSession session);
}
