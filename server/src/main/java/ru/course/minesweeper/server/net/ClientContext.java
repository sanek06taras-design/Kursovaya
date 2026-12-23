package ru.course.minesweeper.server.net;

import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.model.player.PlayerProfile;

/**
 * Потокобезопасный контекст клиентского соединения (профиль игрока и активная сессия).
 */
public class ClientContext {

    private PlayerProfile playerProfile;
    private GameSession currentSession;

    public synchronized PlayerProfile getPlayerProfile() {
        return playerProfile;
    }

    public synchronized void setPlayerProfile(PlayerProfile playerProfile) {
        this.playerProfile = playerProfile;
    }

    public synchronized String getNickname() {
        return playerProfile != null ? playerProfile.getNickname() : null;
    }

    public synchronized boolean isLoggedIn() {
        return playerProfile != null;
    }

    public synchronized GameSession getCurrentSession() {
        return currentSession;
    }

    public synchronized void setCurrentSession(GameSession currentSession) {
        this.currentSession = currentSession;
    }

    /**
     * Очищает профиль и текущую игровую сессию соединения.
     */
    public synchronized void clear() {
        this.playerProfile = null;
        this.currentSession = null;
    }
}
