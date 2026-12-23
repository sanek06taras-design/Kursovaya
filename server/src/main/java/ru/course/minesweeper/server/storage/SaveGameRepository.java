package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.server.model.game.GameSnapshot;

import java.util.Optional;

/**
 * Репозиторий сохранённых партий (один слот на игрока).
 */
public interface SaveGameRepository {

    Optional<GameSnapshot> load(String nickname);

    void save(String nickname, GameSnapshot snapshot);

    void delete(String nickname);

    boolean exists(String nickname);
}
