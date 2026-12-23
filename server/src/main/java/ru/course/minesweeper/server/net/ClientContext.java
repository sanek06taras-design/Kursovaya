package ru.course.minesweeper.server.net;

import ru.course.minesweeper.server.model.game.GameSession;

/**
 * Потокобезопасный контекст одного клиентского соединения (текущий игрок и активная игровая сессия).
 */
public class ClientContext {

    private String nickname;
    private GameSession currentSession;

    public synchronized String getNickname() {
        return nickname;
    }

    public synchronized void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public synchronized boolean isLoggedIn() {
        return nickname != null;
    }

    public synchronized GameSession getCurrentSession() {
        return currentSession;
    }

    public synchronized void setCurrentSession(GameSession currentSession) {
        this.currentSession = currentSession;
    }

    /**
     * Сбрасывает состояние авторизации и текущей игры.
     */
    public synchronized void clear() {
        this.nickname = null;
        this.currentSession = null;
    }
}
