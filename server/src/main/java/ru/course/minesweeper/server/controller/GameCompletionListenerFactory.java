package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.server.model.game.GameListener;
import ru.course.minesweeper.server.model.game.GameSession;
import ru.course.minesweeper.server.model.leaderboard.Leaderboard;
import ru.course.minesweeper.server.model.leaderboard.LeaderboardEntry;
import ru.course.minesweeper.server.model.player.PlayerProfile;
import ru.course.minesweeper.server.net.ClientContext;
import ru.course.minesweeper.server.storage.LeaderboardRepository;
import ru.course.minesweeper.server.storage.PlayerRepository;
import ru.course.minesweeper.server.storage.SaveGameRepository;

import java.util.Objects;

/**
 * Фабрика слушателей завершения игры: обновляет профиль, таблицу рекордов и удаляет завершённое сохранение.
 */
public class GameCompletionListenerFactory {

    private final PlayerRepository playerRepository;
    private final LeaderboardRepository leaderboardRepository;
    private final SaveGameRepository saveGameRepository;
    private final Object completionLock = new Object();

    public GameCompletionListenerFactory(
            PlayerRepository playerRepository,
            LeaderboardRepository leaderboardRepository,
            SaveGameRepository saveGameRepository
    ) {
        this.playerRepository = Objects.requireNonNull(playerRepository, "playerRepository must not be null");
        this.leaderboardRepository = Objects.requireNonNull(leaderboardRepository, "leaderboardRepository must not be null");
        this.saveGameRepository = Objects.requireNonNull(saveGameRepository, "saveGameRepository must not be null");
    }

    /**
     * Создаёт {@link GameListener} для конкретного клиентского соединения.
     *
     * @param ctx контекст соединения
     * @return слушатель завершения партии
     */
    public GameListener createFor(ClientContext ctx) {
        Objects.requireNonNull(ctx, "ctx must not be null");
        return session -> onFinished(ctx, session);
    }

    private void onFinished(ClientContext ctx, GameSession session) {
        PlayerProfile current = ctx.getPlayerProfile();
        if (current == null) {
            return;
        }
        String nickname = current.getNickname();
        synchronized (completionLock) {
            PlayerProfile profile = playerRepository.findByNickname(nickname).orElse(current);
            boolean won = session.getStatus() == GameStatus.WON;
            long elapsedMillis = session.getElapsedMillis();

            boolean personalBest = profile.recordGame(session.getDifficulty(), won, elapsedMillis);
            playerRepository.save(profile);
            ctx.setPlayerProfile(profile);

            boolean enteredTop = false;
            if (won && session.getDifficulty().isRanked()) {
                Leaderboard leaderboard = leaderboardRepository.load();
                LeaderboardEntry entry = new LeaderboardEntry(
                        nickname,
                        session.getScore(),
                        elapsedMillis,
                        System.currentTimeMillis()
                );
                enteredTop = leaderboard.add(session.getDifficulty(), entry);
                leaderboardRepository.save(leaderboard);
            }

            if (won && session.getDifficulty().isRanked()) {
                session.setNewRecord(enteredTop || personalBest);
            }

            if (session.isLoadedFromSave()) {
                saveGameRepository.delete(nickname);
            }
        }
    }
}
