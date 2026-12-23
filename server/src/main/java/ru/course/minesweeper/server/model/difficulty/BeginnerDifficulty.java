package ru.course.minesweeper.server.model.difficulty;

import ru.course.minesweeper.common.DifficultyType;

/**
 * Сложность «Новичок»: 9x9, 10 мин.
 */
public class BeginnerDifficulty extends Difficulty {

    public BeginnerDifficulty() {
        super(9, 9, 10);
    }

    @Override
    public DifficultyType getType() {
        return DifficultyType.BEGINNER;
    }

    @Override
    protected int getScoreMultiplier() {
        return 1;
    }
}
