package ru.course.minesweeper.common;

/**
 * Уровень сложности игры «Сапёр».
 */
public enum DifficultyType {
    BEGINNER("Новичок"),
    INTERMEDIATE("Любитель"),
    EXPERT("Профессионал"),
    CUSTOM("Пользовательский");

    private final String displayName;

    DifficultyType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Возвращает отображаемое название сложности.
     *
     * @return название на русском языке
     */
    public String getDisplayName() {
        return displayName;
    }
}
