package ru.course.minesweeper.client.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Objects;

/**
 * Экран подключения к серверу и входа по никнейму.
 */
public class ConnectPanel extends JPanel {

    @FunctionalInterface
    public interface ConnectAction {
        void onConnect(String host, int port, String nickname);
    }

    private final JTextField hostField = new JTextField("localhost", 18);
    private final JTextField portField = new JTextField("5555", 18);
    private final JTextField nicknameField = new JTextField("Player_1", 18);
    private final JButton connectButton = new JButton("Подключиться и войти");
    private final JLabel infoLabel = new JLabel(" ");

    public ConnectPanel(boolean mockMode, ConnectAction connectAction) {
        Objects.requireNonNull(connectAction, "connectAction must not be null");
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel(mockMode ? "Сапёр (автономный режим --mock)" : "Сапёр — Подключение к серверу");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        gbc.gridx = 0;
        add(new JLabel("Сервер (host):"), gbc);
        gbc.gridx = 1;
        add(hostField, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0;
        add(new JLabel("Порт (port):"), gbc);
        gbc.gridx = 1;
        add(portField, gbc);

        gbc.gridy = 3;
        gbc.gridx = 0;
        add(new JLabel("Никнейм (3..16):"), gbc);
        gbc.gridx = 1;
        add(nicknameField, gbc);

        if (mockMode) {
            hostField.setEnabled(false);
            portField.setEnabled(false);
        }

        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        connectButton.addActionListener(e -> submit(connectAction));
        add(connectButton, gbc);

        gbc.gridy = 5;
        add(infoLabel, gbc);
    }

    public void setBusy(boolean busy, String message) {
        connectButton.setEnabled(!busy);
        infoLabel.setText(message == null ? " " : message);
    }

    private void submit(ConnectAction connectAction) {
        String host = hostField.getText().trim();
        String nick = nicknameField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            infoLabel.setText("Порт должен быть целым числом");
            return;
        }
        setBusy(true, "Подключение...");
        connectAction.onConnect(host, port, nick);
    }
}
