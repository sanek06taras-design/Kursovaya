package ru.course.minesweeper.client.controller;

import org.junit.jupiter.api.Test;
import ru.course.minesweeper.client.model.ClientModel;
import ru.course.minesweeper.client.model.ConnectionState;
import ru.course.minesweeper.client.net.MockServerGateway;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameControllerTest {

    @Test
    void controllerUpdatesModelAfterOpenAndStoresErrorsInLastError() throws Exception {
        MockServerGateway gateway = new MockServerGateway();
        ClientModel model = new ClientModel();
        ExecutorService singleThread = Executors.newSingleThreadExecutor();
        UiExecutor syncUi = Runnable::run;

        List<String> firedProperties = new ArrayList<>();
        model.addPropertyChangeListener(evt -> firedProperties.add(evt.getPropertyName()));

        try (AppController appController = new AppController(gateway, model, singleThread, syncUi)) {
            GameController gameController = appController.getGameController();

            appController.connectAndLogin("localhost", 5555, "Player_1").get(5, TimeUnit.SECONDS);
            assertEquals(ConnectionState.LOGGED_IN, model.getConnectionState());
            assertNotNull(model.getPlayerStats());
            assertEquals("Player_1", model.getPlayerStats().nickname());
            assertNotNull(model.getCurrentGame());
            assertEquals(GameStatus.NOT_STARTED, model.getCurrentGame().status());

            // Открываем клетку (4,4) и ждём завершения очереди single-thread executor
            gameController.onOpen(4, 4);
            singleThread.submit(() -> { }).get(5, TimeUnit.SECONDS);

            assertEquals(GameStatus.IN_PROGRESS, model.getCurrentGame().status());
            assertEquals(CellVisualState.OPENED, model.getCurrentGame().cellAt(4, 4).state());

            // Проверяем, что ErrorResponse попадает в model.lastError
            gateway.setForcedNextResponse(new ErrorResponse(ErrorCode.INVALID_MOVE, "Неверный ход"));
            gameController.onOpen(99, 99);
            singleThread.submit(() -> { }).get(5, TimeUnit.SECONDS);

            assertNotNull(model.getLastError());
            assertTrue(model.getLastError().contains("INVALID_MOVE"));
            assertTrue(firedProperties.contains(ClientModel.PROP_GAME));
            assertTrue(firedProperties.contains(ClientModel.PROP_ERROR));

            // Проверяем лидерборд и профиль
            gameController.onShowLeaderboard(DifficultyType.BEGINNER);
            gameController.onShowProfile();
            singleThread.submit(() -> { }).get(5, TimeUnit.SECONDS);

            assertEquals(2, model.getLeaderboard().size());
            assertEquals("Player_1", model.getPlayerStats().nickname());
        }
    }
}
