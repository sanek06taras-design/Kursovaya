package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.server.model.game.GameSnapshot;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Файловая реализация {@link SaveGameRepository} ({@code data/saves/<nick>.ser}).
 */
public class FileSaveGameRepository implements SaveGameRepository {

    private final Path savesDir;
    private final AtomicFileIO fileIO;

    public FileSaveGameRepository(Path dataDir, AtomicFileIO fileIO) {
        this.savesDir = Objects.requireNonNull(dataDir, "dataDir must not be null").resolve("saves");
        this.fileIO = Objects.requireNonNull(fileIO, "fileIO must not be null");
    }

    @Override
    public Optional<GameSnapshot> load(String nickname) {
        String valid = NicknameValidator.validate(nickname);
        Path target = fileIO.resolveSafe(savesDir, valid + ".ser");
        return fileIO.readObject(target, GameSnapshot.class);
    }

    @Override
    public void save(String nickname, GameSnapshot snapshot) {
        String valid = NicknameValidator.validate(nickname);
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        Path target = fileIO.resolveSafe(savesDir, valid + ".ser");
        fileIO.writeObject(target, snapshot);
    }

    @Override
    public void delete(String nickname) {
        String valid = NicknameValidator.validate(nickname);
        Path target = fileIO.resolveSafe(savesDir, valid + ".ser");
        fileIO.deleteIfExists(target);
    }

    @Override
    public boolean exists(String nickname) {
        String valid = NicknameValidator.validate(nickname);
        Path target = fileIO.resolveSafe(savesDir, valid + ".ser");
        return fileIO.exists(target);
    }
}
