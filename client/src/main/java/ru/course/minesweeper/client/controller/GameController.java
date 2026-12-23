package ru.course.minesweeper.client.controller;

import ru.course.minesweeper.client.model.ClientModel;
import ru.course.minesweeper.client.net.ServerException;
import ru.course.minesweeper.client.net.ServerGateway;
import ru.course.minesweeper.client.view.UserActionListener;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.ChordRequest;
import ru.course.minesweeper.common.protocol.request.GetLeaderboardRequest;
import ru.course.minesweeper.common.protocol.request.GetProfileRequest;
import ru.course.minesweeper.common.protocol.request.GetStateRequest;
import ru.course.minesweeper.common.protocol.request.LoadGameRequest;
import ru.course.minesweeper.common.protocol.request.NewGameRequest;
import ru.course.minesweeper.common.protocol.request.OpenCellRequest;
import ru.course.minesweeper.common.protocol.request.SaveGameRequest;
import ru.course.minesweeper.common.protocol.request.ToggleFlagRequest;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.common.protocol.response.LeaderboardResponse;
import ru.course.minesweeper.common.protocol.response.OkResponse;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * Контроллер игровых действий: выполняет все сетевые запросы вне EDT и обновляет {@link ClientModel} через {@link UiExecutor}.
 */
public class GameController implements UserActionListener {

    private final ServerGateway gateway;
    private final ClientModel model;
    private final ExecutorService networkExecutor;
    private final UiExecutor uiExecutor;

    public GameController(
            ServerGateway gateway,
            ClientModel model,
            ExecutorService networkExecutor,
            UiExecutor uiExecutor
    ) {
        this.gateway = Objects.requireNonNull(gateway, "gateway must not be null");
        this.model = Objects.requireNonNull(model, "model must not be null");
        this.networkExecutor = Objects.requireNonNull(networkExecutor, "networkExecutor must not be null");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor must not be null");
    }

    @Override
    public void onOpen(int row, int col) {
        sendAsync(new OpenCellRequest(row, col), null);
    }

    @Override
    public void onFlag(int row, int col) {
        sendAsync(new ToggleFlagRequest(row, col), null);
    }

    @Override
    public void onChord(int row, int col) {
        sendAsync(new ChordRequest(row, col), null);
    }

    @Override
    public void onNewGame(DifficultyType type, int rows, int cols, int mines) {
        sendAsync(new NewGameRequest(type, rows, cols, mines), null);
    }

    @Override
    public void onSave() {
        sendAsync(new SaveGameRequest(), "Партия успешно сохранена");
    }

    @Override
    public void onLoad() {
        sendAsync(new LoadGameRequest(), "Партия загружена");
    }

    @Override
    public void onShowLeaderboard(DifficultyType type) {
        sendAsync(new GetLeaderboardRequest(type), null);
    }

    @Override
    public void onShowProfile() {
        sendAsync(new GetProfileRequest(), null);
    }

    /**
     * Запрашивает актуальное состояние текущей партии с сервера.
     */
    public void refreshState() {
        sendAsync(new GetStateRequest(), null);
    }

    /**
     * Отправляет запрос в однопоточный сетевой исполнитель и передаёт результат в UI-поток.
     *
     * @param request   запрос
     * @param okMessage сообщение при получении {@link OkResponse}
     * @return {@link Future} выполнения задачи
     */
    public Future<?> sendAsync(Request request, String okMessage) {
        return networkExecutor.submit(() -> {
            try {
                Response response = gateway.send(request);
                uiExecutor.execute(() -> applyResponse(response, okMessage));
            } catch (ServerException e) {
                uiExecutor.execute(() -> model.setLastError(e.getMessage()));
            }
        });
    }

    private void applyResponse(Response response, String okMessage) {
        if (response instanceof GameResponse gameResp) {
            model.setCurrentGame(gameResp.game());
            if (okMessage != null) {
                model.setStatusMessage(okMessage);
            }
        } else if (response instanceof ProfileResponse profileResp) {
            model.setPlayerStats(profileResp.stats());
        } else if (response instanceof LeaderboardResponse lbResp) {
            model.setLeaderboard(lbResp.type(), lbResp.entries());
        } else if (response instanceof OkResponse) {
            if (okMessage != null) {
                model.setStatusMessage(okMessage);
            }
        } else if (response instanceof ErrorResponse errResp) {
            model.setLastError(errResp.code() + ": " + errResp.message());
        }
    }
}
