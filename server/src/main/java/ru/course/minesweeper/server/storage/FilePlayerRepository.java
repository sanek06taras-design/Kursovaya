package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.server.model.player.PlayerProfile;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Файловая реализация {@link PlayerRepository} ({@code data/players/<nick>.ser}).
 */
public class FilePlayerRepository implements PlayerRepository {

    private final Path playersDir;
    private final AtomicFileIO fileIO;

    public FilePlayerRepository(Path dataDir, AtomicFileIO fileIO) {
        this.playersDir = Objects.requireNonNull(dataDir, "dataDir must not be null").resolve("players");
        this.fileIO = Objects.requireNonNull(fileIO, "fileIO must not be null");
    }

    @Override
    public Optional<PlayerProfile> findByNickname(String nickname) {
        String valid = NicknameValidator.validate(nickname);
        Path target = fileIO.resolveSafe(playersDir, valid + ".ser");
        return fileIO.readObject(target, PlayerProfile.class);
    }

    @Override
    public void save(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile must not be null");
        String valid = NicknameValidator.validate(profile.getNickname());
        Path target = fileIO.resolveSafe(playersDir, valid + ".ser");
        fileIO.writeObject(target, profile);
    }
}
