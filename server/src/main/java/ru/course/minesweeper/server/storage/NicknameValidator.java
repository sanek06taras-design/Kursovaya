package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.server.model.exception.GameException;

import java.util.regex.Pattern;

/**
 * Валидатор никнейма игрока с защитой от path traversal.
 */
public final class NicknameValidator {

    private static final Pattern PATTERN = Pattern.compile("^[A-Za-zА-Яа-я0-9_]{3,16}$");

    private NicknameValidator() {
    }

    /**
     * Проверяет корректность никнейма и выбрасывает {@link GameException} при нарушении формата.
     *
     * @param nickname никнейм
     * @return валидный никнейм
     */
    public static String validate(String nickname) {
        if (nickname == null || !PATTERN.matcher(nickname).matches()) {
            throw new GameException(
                    ErrorCode.INVALID_NICKNAME,
                    "Никнейм должен содержать 3..16 символов (латиница, кириллица, цифры, _)"
            );
        }
        return nickname;
    }
}
