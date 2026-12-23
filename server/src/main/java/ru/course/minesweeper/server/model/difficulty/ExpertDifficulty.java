package ru.course.minesweeper.server.model.difficulty;

import ru.course.minesweeper.common.DifficultyType;

/**
 * Сложность «Профессионал»: 16x30, 99 мин.
 */
public class ExpertDifficulty extends Difficulty {

    public ExpertDifficulty() {
        super(16, 30, 99);
    }

    @Override
    public DifficultyType getType() {
        return DifficultyType.EXPERT;
    }

    @Override
    protected int getScoreMultiplier() {
        return 6;
    }
}
