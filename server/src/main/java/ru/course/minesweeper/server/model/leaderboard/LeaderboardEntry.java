package ru.course.minesweeper.server.model.leaderboard;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;
import java.util.Objects;

/**
 * Запись в таблице рекордов. Сортировка: score по убыванию, затем timeMillis по возрастанию.
 */
public final class LeaderboardEntry implements Serializable, Comparable<LeaderboardEntry> {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Comparator<LeaderboardEntry> ORDER =
            Comparator.comparingInt(LeaderboardEntry::getScore).reversed()
                    .thenComparingLong(LeaderboardEntry::getTimeMillis)
                    .thenComparingLong(LeaderboardEntry::getFinishedAtEpochMs);

    private final String nickname;
    private final int score;
    private final long timeMillis;
    private final long finishedAtEpochMs;

    public LeaderboardEntry(String nickname, int score, long timeMillis, long finishedAtEpochMs) {
        this.nickname = Objects.requireNonNull(nickname, "nickname must not be null");
        if (score < 0 || timeMillis < 0) {
            throw new IllegalArgumentException("score and timeMillis must be non-negative");
        }
        this.score = score;
        this.timeMillis = timeMillis;
        this.finishedAtEpochMs = finishedAtEpochMs;
    }

    public String getNickname() {
        return nickname;
    }

    public int getScore() {
        return score;
    }

    public long getTimeMillis() {
        return timeMillis;
    }

    public long getFinishedAtEpochMs() {
        return finishedAtEpochMs;
    }

    @Override
    public int compareTo(LeaderboardEntry other) {
        return ORDER.compare(this, other);
    }
}
