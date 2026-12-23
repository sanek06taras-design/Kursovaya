package ru.course.minesweeper.client;

import ru.course.minesweeper.client.controller.AppController;
import ru.course.minesweeper.client.model.ClientModel;
import ru.course.minesweeper.client.net.MockServerGateway;
import ru.course.minesweeper.client.net.ServerGateway;
import ru.course.minesweeper.client.net.SocketServerGateway;
import ru.course.minesweeper.client.view.MainFrame;

import javax.swing.SwingUtilities;
import java.util.Arrays;

/**
 * Точка входа Swing-клиента игры «Сапёр». Аргумент {@code --mock} включает {@link MockServerGateway}.
 */
public final class ClientMain {

    private ClientMain() {
    }

    public static void main(String[] args) {
        boolean mockMode = Arrays.asList(args).contains("--mock");
        ServerGateway gateway = mockMode ? new MockServerGateway() : new SocketServerGateway();
        ClientModel model = new ClientModel();
        AppController appController = new AppController(gateway, model, SwingUtilities::invokeLater);

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(model, appController, mockMode);
            frame.setVisible(true);
        });
    }
}
