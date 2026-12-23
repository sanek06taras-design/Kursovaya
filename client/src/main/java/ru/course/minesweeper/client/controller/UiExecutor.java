package ru.course.minesweeper.client.controller;

/**
 * Абстракция доставки обновлений модели и UI в поток пользовательского интерфейса
 * ({@code SwingUtilities::invokeLater} в приложении, синхронный вызов в тестах).
 */
@FunctionalInterface
public interface UiExecutor {

    void execute(Runnable task);
}
