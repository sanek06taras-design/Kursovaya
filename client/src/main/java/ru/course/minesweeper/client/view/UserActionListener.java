package ru.course.minesweeper.client.view;

import ru.course.minesweeper.common.DifficultyType;

/**
 * Интерфейс пользовательских действий, передаваемых из View в контроллер (строгий MVC).
 */
public interface UserActionListener {

    void onOpen(int row, int col);

    void onFlag(int row, int col);

    void onChord(int row, int col);

    void onNewGame(DifficultyType type, int rows, int cols, int mines);

    void onSave();

    void onLoad();

    void onShowLeaderboard(DifficultyType type);

    void onShowProfile();
}
