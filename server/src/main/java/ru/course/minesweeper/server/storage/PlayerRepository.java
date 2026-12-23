package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.server.model.player.PlayerProfile;

import java.util.Optional;

/**
 * Репозиторий профилей игроков.
 */
public interface PlayerRepository {

    Optional<PlayerProfile> findByNickname(String nickname);

    void save(PlayerProfile profile);
}
