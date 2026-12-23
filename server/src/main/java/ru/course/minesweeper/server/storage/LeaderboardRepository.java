package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.server.model.leaderboard.Leaderboard;

/**
 * Репозиторий таблицы рекордов.
 */
public interface LeaderboardRepository {

    Leaderboard load();

    void save(Leaderboard leaderboard);
}
