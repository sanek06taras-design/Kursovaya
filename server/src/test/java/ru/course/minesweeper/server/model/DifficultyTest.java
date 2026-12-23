package ru.course.minesweeper.server.model;

import org.junit.jupiter.api.Test;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.server.model.difficulty.BeginnerDifficulty;
import ru.course.minesweeper.server.model.difficulty.CustomDifficulty;
import ru.course.minesweeper.server.model.difficulty.Difficulty;
import ru.course.minesweeper.server.model.difficulty.DifficultyFactory;
import ru.course.minesweeper.server.model.difficulty.ExpertDifficulty;
import ru.course.minesweeper.server.model.difficulty.IntermediateDifficulty;
import ru.course.minesweeper.server.model.exception.GameException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DifficultyTest {

    @Test
    void standardDifficultiesHaveExpectedParametersAndScores() {
        Difficulty beginner = DifficultyFactory.create(DifficultyType.BEGINNER, 0, 0, 0);
        assertEquals(9, beginner.getRows());
        assertEquals(9, beginner.getCols());
        assertEquals(10, beginner.getMines());
        assertTrue(beginner.isRanked());
        assertEquals(990, beginner.calculateScore(10_000L));
        assertEquals(0, beginner.calculateScore(1_500_000L));

        Difficulty intermediate = DifficultyFactory.create(DifficultyType.INTERMEDIATE, 0, 0, 0);
        assertEquals(16, intermediate.getRows());
        assertEquals(16, intermediate.getCols());
        assertEquals(40, intermediate.getMines());
        assertTrue(intermediate.isRanked());
        assertEquals(2970, intermediate.calculateScore(10_000L));

        Difficulty expert = DifficultyFactory.create(DifficultyType.EXPERT, 0, 0, 0);
        assertEquals(16, expert.getRows());
        assertEquals(30, expert.getCols());
        assertEquals(99, expert.getMines());
        assertTrue(expert.isRanked());
        assertEquals(5940, expert.calculateScore(10_000L));

        Difficulty custom = DifficultyFactory.create(DifficultyType.CUSTOM, 10, 12, 15);
        assertEquals(10, custom.getRows());
        assertEquals(12, custom.getCols());
        assertEquals(15, custom.getMines());
        assertFalse(custom.isRanked());
        assertEquals(0, custom.calculateScore(1_000L));

        assertEquals(DifficultyType.BEGINNER, new BeginnerDifficulty().getType());
        assertEquals(DifficultyType.INTERMEDIATE, new IntermediateDifficulty().getType());
        assertEquals(DifficultyType.EXPERT, new ExpertDifficulty().getType());
    }

    @Test
    void customDifficultyValidatesBounds() {
        GameException lowRows = assertThrows(GameException.class, () -> new CustomDifficulty(4, 10, 5));
        assertEquals(ErrorCode.INVALID_DIFFICULTY, lowRows.getErrorCode());

        GameException highRows = assertThrows(GameException.class, () -> new CustomDifficulty(25, 10, 5));
        assertEquals(ErrorCode.INVALID_DIFFICULTY, highRows.getErrorCode());

        GameException lowCols = assertThrows(GameException.class, () -> new CustomDifficulty(5, 4, 5));
        assertEquals(ErrorCode.INVALID_DIFFICULTY, lowCols.getErrorCode());

        GameException highCols = assertThrows(GameException.class, () -> new CustomDifficulty(5, 31, 5));
        assertEquals(ErrorCode.INVALID_DIFFICULTY, highCols.getErrorCode());

        GameException zeroMines = assertThrows(GameException.class, () -> new CustomDifficulty(5, 5, 0));
        assertEquals(ErrorCode.INVALID_DIFFICULTY, zeroMines.getErrorCode());

        // 5*5 - 9 = 16 max mines
        GameException tooManyMines = assertThrows(GameException.class, () -> new CustomDifficulty(5, 5, 17));
        assertEquals(ErrorCode.INVALID_DIFFICULTY, tooManyMines.getErrorCode());

        Difficulty maxValid = new CustomDifficulty(5, 5, 16);
        assertEquals(16, maxValid.getMines());

        GameException nullType = assertThrows(GameException.class, () -> DifficultyFactory.create(null, 5, 5, 1));
        assertEquals(ErrorCode.INVALID_DIFFICULTY, nullType.getErrorCode());
    }
}
