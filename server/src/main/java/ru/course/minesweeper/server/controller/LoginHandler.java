package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.dto.PlayerStatsDto;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.LoginRequest;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;
import ru.course.minesweeper.server.model.exception.GameException;
import ru.course.minesweeper.server.net.ClientContext;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Обработчик входа игрока (на этапе 2 проверяет никнейм и возвращает профиль с нулевой статистикой).
 */
public class LoginHandler implements RequestHandler<LoginRequest> {

    private static final Pattern NICKNAME_PATTERN = Pattern.compile("^[A-Za-zА-Яа-я0-9_]{3,16}$");

    @Override
    public Class<LoginRequest> requestType() {
        return LoginRequest.class;
    }

    @Override
    public Response handle(LoginRequest req, ClientContext ctx) {
        String nickname = req.nickname();
        if (nickname == null || !NICKNAME_PATTERN.matcher(nickname).matches()) {
            throw new GameException(
                    ErrorCode.INVALID_NICKNAME,
                    "Никнейм должен содержать 3..16 символов (буквы, цифры, _)"
            );
        }
        ctx.clear();
        ctx.setNickname(nickname);
        return new ProfileResponse(new PlayerStatsDto(nickname, 0, 0, Map.of(), false));
    }
}
