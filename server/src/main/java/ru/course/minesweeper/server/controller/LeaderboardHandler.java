package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.GetLeaderboardRequest;
import ru.course.minesweeper.common.protocol.response.LeaderboardResponse;
import ru.course.minesweeper.server.model.exception.GameException;
import ru.course.minesweeper.server.model.leaderboard.Leaderboard;
import ru.course.minesweeper.server.net.ClientContext;
import ru.course.minesweeper.server.storage.LeaderboardRepository;

import java.util.Objects;

/**
 * Обработчик запроса таблицы рекордов.
 */
public class LeaderboardHandler implements RequestHandler<GetLeaderboardRequest> {

    private final LeaderboardRepository leaderboardRepository;

    public LeaderboardHandler(LeaderboardRepository leaderboardRepository) {
        this.leaderboardRepository = Objects.requireNonNull(leaderboardRepository, "leaderboardRepository must not be null");
    }

    @Override
    public Class<GetLeaderboardRequest> requestType() {
        return GetLeaderboardRequest.class;
    }

    @Override
    public Response handle(GetLeaderboardRequest req, ClientContext ctx) {
        HandlerGuards.requireLoggedIn(ctx);
        DifficultyType type = req.type();
        if (type == null) {
            throw new GameException(ErrorCode.INVALID_DIFFICULTY, "Не указана сложность для таблицы рекордов");
        }
        Leaderboard leaderboard = leaderboardRepository.load();
        return new LeaderboardResponse(type, leaderboard.toDtoList(type));
    }
}
