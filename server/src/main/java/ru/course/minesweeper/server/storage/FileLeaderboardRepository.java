package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.server.model.leaderboard.Leaderboard;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Файловая реализация {@link LeaderboardRepository} ({@code data/leaderboard.ser}).
 */
public class FileLeaderboardRepository implements LeaderboardRepository {

    private final Path leaderboardFile;
    private final AtomicFileIO fileIO;

    public FileLeaderboardRepository(Path dataDir, AtomicFileIO fileIO) {
        Objects.requireNonNull(dataDir, "dataDir must not be null");
        this.fileIO = Objects.requireNonNull(fileIO, "fileIO must not be null");
        this.leaderboardFile = this.fileIO.resolveSafe(dataDir, "leaderboard.ser");
    }

    @Override
    public Leaderboard load() {
        return fileIO.readObject(leaderboardFile, Leaderboard.class).orElseGet(Leaderboard::new);
    }

    @Override
    public void save(Leaderboard leaderboard) {
        Objects.requireNonNull(leaderboard, "leaderboard must not be null");
        fileIO.writeObject(leaderboardFile, leaderboard);
    }
}
