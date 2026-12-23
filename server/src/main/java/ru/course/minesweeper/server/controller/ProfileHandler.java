package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.GetProfileRequest;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;
import ru.course.minesweeper.server.model.player.PlayerProfile;
import ru.course.minesweeper.server.net.ClientContext;
import ru.course.minesweeper.server.storage.PlayerRepository;
import ru.course.minesweeper.server.storage.SaveGameRepository;

import java.util.Objects;

/**
 * Обработчик запроса профиля и статистики текущего игрока.
 */
public class ProfileHandler implements RequestHandler<GetProfileRequest> {

    private final PlayerRepository playerRepository;
    private final SaveGameRepository saveGameRepository;

    public ProfileHandler(PlayerRepository playerRepository, SaveGameRepository saveGameRepository) {
        this.playerRepository = Objects.requireNonNull(playerRepository, "playerRepository must not be null");
        this.saveGameRepository = Objects.requireNonNull(saveGameRepository, "saveGameRepository must not be null");
    }

    @Override
    public Class<GetProfileRequest> requestType() {
        return GetProfileRequest.class;
    }

    @Override
    public Response handle(GetProfileRequest req, ClientContext ctx) {
        HandlerGuards.requireLoggedIn(ctx);
        String nickname = ctx.getNickname();
        PlayerProfile profile = playerRepository.findByNickname(nickname)
                .orElse(ctx.getPlayerProfile());
        ctx.setPlayerProfile(profile);
        boolean hasSaved = saveGameRepository.exists(nickname);
        return new ProfileResponse(profile.toDto(hasSaved));
    }
}
