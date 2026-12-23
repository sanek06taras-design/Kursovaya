package ru.course.minesweeper.client.model;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.common.dto.LeaderboardEntryDto;
import ru.course.minesweeper.common.dto.PlayerStatsDto;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Клиентская MVC-модель с оповещением представлений через {@link PropertyChangeSupport}.
 */
public class ClientModel {

    public static final String PROP_GAME = "currentGame";
    public static final String PROP_PROFILE = "playerStats";
    public static final String PROP_LEADERBOARD = "leaderboard";
    public static final String PROP_ERROR = "lastError";
    public static final String PROP_STATUS = "statusMessage";
    public static final String PROP_CONNECTION_STATE = "connectionState";

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private GameDto currentGame;
    private long lastGameUpdateNanos;
    private PlayerStatsDto playerStats;
    private DifficultyType leaderboardDifficulty = DifficultyType.BEGINNER;
    private List<LeaderboardEntryDto> leaderboard = List.of();
    private String lastError;
    private String statusMessage;
    private ConnectionState connectionState = ConnectionState.DISCONNECTED;

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        pcs.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        pcs.removePropertyChangeListener(listener);
    }

    public GameDto getCurrentGame() {
        return currentGame;
    }

    public long getLastGameUpdateNanos() {
        return lastGameUpdateNanos;
    }

    public void setCurrentGame(GameDto currentGame) {
        GameDto old = this.currentGame;
        this.currentGame = currentGame;
        this.lastGameUpdateNanos = System.nanoTime();
        pcs.firePropertyChange(PROP_GAME, old, currentGame);
    }

    public PlayerStatsDto getPlayerStats() {
        return playerStats;
    }

    public void setPlayerStats(PlayerStatsDto playerStats) {
        PlayerStatsDto old = this.playerStats;
        this.playerStats = playerStats;
        pcs.firePropertyChange(PROP_PROFILE, old, playerStats);
    }

    public DifficultyType getLeaderboardDifficulty() {
        return leaderboardDifficulty;
    }

    public List<LeaderboardEntryDto> getLeaderboard() {
        return leaderboard;
    }

    public void setLeaderboard(DifficultyType difficulty, List<LeaderboardEntryDto> entries) {
        List<LeaderboardEntryDto> old = this.leaderboard;
        this.leaderboardDifficulty = difficulty == null ? DifficultyType.BEGINNER : difficulty;
        this.leaderboard = entries == null ? List.of() : Collections.unmodifiableList(entries);
        pcs.firePropertyChange(PROP_LEADERBOARD, old, this.leaderboard);
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        String old = this.lastError;
        this.lastError = lastError;
        // Всегда оповещаем об ошибке, даже если текст повторился
        pcs.firePropertyChange(PROP_ERROR, null, lastError);
        if (Objects.equals(old, lastError) && lastError == null) {
            return;
        }
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
        pcs.firePropertyChange(PROP_STATUS, null, statusMessage);
    }

    public ConnectionState getConnectionState() {
        return connectionState;
    }

    public void setConnectionState(ConnectionState connectionState) {
        ConnectionState old = this.connectionState;
        this.connectionState = Objects.requireNonNull(connectionState, "connectionState must not be null");
        pcs.firePropertyChange(PROP_CONNECTION_STATE, old, connectionState);
    }
}
