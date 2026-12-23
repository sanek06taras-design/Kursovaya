package ru.course.minesweeper.client.controller;

import ru.course.minesweeper.client.model.ClientModel;
import ru.course.minesweeper.client.model.ConnectionState;
import ru.course.minesweeper.client.net.ServerException;
import ru.course.minesweeper.client.net.ServerGateway;
import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.request.LoginRequest;
import ru.course.minesweeper.common.protocol.request.LogoutRequest;
import ru.course.minesweeper.common.protocol.request.NewGameRequest;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Контроллер уровня приложения: подключение к серверу, вход/выход и навигация между экранами.
 */
public class AppController implements AutoCloseable {

    private final ServerGateway gateway;
    private final ClientModel model;
    private final ExecutorService networkExecutor;
    private final UiExecutor uiExecutor;
    private final GameController gameController;

    public AppController(ServerGateway gateway, ClientModel model, UiExecutor uiExecutor) {
        this(gateway, model, createSingleThreadExecutor(), uiExecutor);
    }

    public AppController(
            ServerGateway gateway,
            ClientModel model,
            ExecutorService networkExecutor,
            UiExecutor uiExecutor
    ) {
        this.gateway = Objects.requireNonNull(gateway, "gateway must not be null");
        this.model = Objects.requireNonNull(model, "model must not be null");
        this.networkExecutor = Objects.requireNonNull(networkExecutor, "networkExecutor must not be null");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor must not be null");
        this.gameController = new GameController(gateway, model, networkExecutor, uiExecutor);
    }

    public GameController getGameController() {
        return gameController;
    }

    public ClientModel getModel() {
        return model;
    }

    /**
     * Подключается к серверу, выполняет логин и сразу стартует партию «Новичок».
     *
     * @param host     адрес сервера
     * @param port     порт сервера
     * @param nickname никнейм игрока
     * @return {@link Future} выполнения операции
     */
    public Future<?> connectAndLogin(String host, int port, String nickname) {
        return networkExecutor.submit(() -> {
            try {
                gateway.connect(host, port);
                uiExecutor.execute(() -> model.setConnectionState(ConnectionState.CONNECTED));

                Response loginResp = gateway.send(new LoginRequest(nickname));
                if (loginResp instanceof ProfileResponse profileResp) {
                    Response gameResp = gateway.send(new NewGameRequest(DifficultyType.BEGINNER, 0, 0, 0));
                    uiExecutor.execute(() -> {
                        model.setPlayerStats(profileResp.stats());
                        model.setConnectionState(ConnectionState.LOGGED_IN);
                        if (gameResp instanceof GameResponse gr) {
                            model.setCurrentGame(gr.game());
                        }
                    });
                } else if (loginResp instanceof ErrorResponse err) {
                    gateway.close();
                    uiExecutor.execute(() -> {
                        model.setConnectionState(ConnectionState.DISCONNECTED);
                        model.setLastError(err.code() + ": " + err.message());
                    });
                }
            } catch (ServerException e) {
                gateway.close();
                uiExecutor.execute(() -> {
                    model.setConnectionState(ConnectionState.DISCONNECTED);
                    model.setLastError(e.getMessage());
                });
            }
        });
    }

    /**
     * Выполняет выход из профиля и разрывает соединение.
     *
     * @return {@link Future} выполнения операции
     */
    public Future<?> logout() {
        return networkExecutor.submit(() -> {
            try {
                if (gateway.isConnected()) {
                    gateway.send(new LogoutRequest());
                }
            } catch (ServerException ignored) {
                // Соединение могло быть уже закрыто сервером
            } finally {
                gateway.close();
                uiExecutor.execute(() -> {
                    model.setCurrentGame(null);
                    model.setPlayerStats(null);
                    model.setConnectionState(ConnectionState.DISCONNECTED);
                });
            }
        });
    }

    @Override
    public void close() {
        networkExecutor.shutdownNow();
        gateway.close();
    }

    private static ExecutorService createSingleThreadExecutor() {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "minesweeper-client-net");
            t.setDaemon(true);
            return t;
        });
    }
}
