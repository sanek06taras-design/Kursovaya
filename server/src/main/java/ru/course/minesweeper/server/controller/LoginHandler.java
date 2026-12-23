package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.LoginRequest;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;
import ru.course.minesweeper.server.model.player.PlayerProfile;
import ru.course.minesweeper.server.net.ClientContext;
import ru.course.minesweeper.server.storage.NicknameValidator;
import ru.course.minesweeper.server.storage.PlayerRepository;
import ru.course.minesweeper.server.storage.SaveGameRepository;

import java.util.Objects;

/**
 * Обработчик входа игрока: валидирует ник, загружает или создаёт профиль в хранилище.
 */
public class LoginHandler implements RequestHandler<LoginRequest> {

    private final PlayerRepository playerRepository;
    private final SaveGameRepository saveGameRepository;

    public LoginHandler(PlayerRepository playerRepository, SaveGameRepository saveGameRepository) {
        this.playerRepository = Objects.requireNonNull(playerRepository, "playerRepository must not be null");
        this.saveGameRepository = Objects.requireNonNull(saveGameRepository, "saveGameRepository must not be null");
    }

    @Override
    public Class<LoginRequest> requestType() {
        return LoginRequest.class;
    }

    @Override
    public Response handle(LoginRequest req, ClientContext ctx) {
        String nickname = NicknameValidator.validate(req.nickname());
        PlayerProfile profile = playerRepository.findByNickname(nickname)
                .orElseGet(() -> {
                    PlayerProfile created = new PlayerProfile(nickname);
                    playerRepository.save(created);
                    return created;
                });
        ctx.clear();
        ctx.setPlayerProfile(profile);
        boolean hasSaved = saveGameRepository.exists(nickname);
        return new ProfileResponse(profile.toDto(hasSaved));
    }
}
