package ru.course.minesweeper.server.model.player;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.dto.PlayerStatsDto;
import ru.course.minesweeper.server.model.difficulty.Difficulty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Профиль игрока с накопленной статистикой и лучшими временами по сложностям.
 */
public class PlayerProfile implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String nickname;
    private final long createdAt;
    private int gamesPlayed;
    private int gamesWon;
    private final Map<DifficultyType, Long> bestTimes;

    public PlayerProfile(String nickname) {
        this.nickname = Objects.requireNonNull(nickname, "nickname must not be null");
        this.createdAt = System.currentTimeMillis();
        this.gamesPlayed = 0;
        this.gamesWon = 0;
        this.bestTimes = new EnumMap<>(DifficultyType.class);
    }

    public String getNickname() {
        return nickname;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public synchronized int getGamesPlayed() {
        return gamesPlayed;
    }

    public synchronized int getGamesWon() {
        return gamesWon;
    }

    public synchronized Map<DifficultyType, Long> getBestTimes() {
        return Collections.unmodifiableMap(new EnumMap<>(bestTimes));
    }

    /**
     * Фиксирует результат завершённой партии в профиле игрока.
     *
     * @param difficulty    сложность партии
     * @param won           признак победы
     * @param elapsedMillis время партии в миллисекундах
     * @return {@code true}, если установлен новый личный рекорд времени на рейтинговой сложности
     */
    public synchronized boolean recordGame(Difficulty difficulty, boolean won, long elapsedMillis) {
        Objects.requireNonNull(difficulty, "difficulty must not be null");
        gamesPlayed++;
        if (!won) {
            return false;
        }
        gamesWon++;
        if (!difficulty.isRanked()) {
            return false;
        }
        DifficultyType type = difficulty.getType();
        Long currentBest = bestTimes.get(type);
        if (currentBest == null || elapsedMillis < currentBest) {
            bestTimes.put(type, Math.max(0L, elapsedMillis));
            return true;
        }
        return false;
    }

    /**
     * Преобразует профиль в сетевой DTO.
     *
     * @param hasSavedGame наличие сохранённой партии у игрока
     * @return DTO статистики игрока
     */
    public synchronized PlayerStatsDto toDto(boolean hasSavedGame) {
        return new PlayerStatsDto(nickname, gamesPlayed, gamesWon, bestTimes, hasSavedGame);
    }
}
