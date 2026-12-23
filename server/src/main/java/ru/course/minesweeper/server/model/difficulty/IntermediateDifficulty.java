package ru.course.minesweeper.server.model.difficulty;

import ru.course.minesweeper.common.DifficultyType;

/**
 * Сложность «Любитель»: 16x16, 40 мин.
 */
public class IntermediateDifficulty extends Difficulty {

    public IntermediateDifficulty() {
        super(16, 16, 40);
    }

    @Override
    public DifficultyType getType() {
        return DifficultyType.INTERMEDIATE;
    }

    @Override
    protected int getScoreMultiplier() {
        return 3;
    }
}
