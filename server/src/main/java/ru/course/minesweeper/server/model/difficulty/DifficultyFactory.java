package ru.course.minesweeper.server.model.difficulty;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.server.model.exception.GameException;

import java.util.EnumMap;
import java.util.Map;

/**
 * Фабрика создания объектов сложности по {@link DifficultyType}.
 */
public final class DifficultyFactory {

    @FunctionalInterface
    private interface Creator {
        Difficulty create(int rows, int cols, int mines);
    }

    private static final Map<DifficultyType, Creator> CREATORS = new EnumMap<>(DifficultyType.class);

    static {
        CREATORS.put(DifficultyType.BEGINNER, (r, c, m) -> new BeginnerDifficulty());
        CREATORS.put(DifficultyType.INTERMEDIATE, (r, c, m) -> new IntermediateDifficulty());
        CREATORS.put(DifficultyType.EXPERT, (r, c, m) -> new ExpertDifficulty());
        CREATORS.put(DifficultyType.CUSTOM, CustomDifficulty::new);
    }

    private DifficultyFactory() {
    }

    /**
     * Создаёт экземпляр {@link Difficulty}.
     *
     * @param type  тип сложности
     * @param rows  строки (для CUSTOM)
     * @param cols  столбцы (для CUSTOM)
     * @param mines мины (для CUSTOM)
     * @return объект сложности
     */
    public static Difficulty create(DifficultyType type, int rows, int cols, int mines) {
        if (type == null) {
            throw new GameException(ErrorCode.INVALID_DIFFICULTY, "Тип сложности не задан");
        }
        Creator creator = CREATORS.get(type);
        if (creator == null) {
            throw new GameException(ErrorCode.INVALID_DIFFICULTY, "Неизвестная сложность: " + type);
        }
        return creator.create(rows, cols, mines);
    }
}
