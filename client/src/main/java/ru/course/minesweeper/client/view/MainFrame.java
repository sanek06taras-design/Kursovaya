package ru.course.minesweeper.client.view;

import ru.course.minesweeper.client.controller.AppController;
import ru.course.minesweeper.client.model.ClientModel;
import ru.course.minesweeper.client.model.ConnectionState;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.GameDto;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Objects;

/**
 * Главное окно приложения «Сапёр» с {@link CardLayout} и меню «Игра / Рекорды / Профиль».
 */
public class MainFrame extends JFrame implements PropertyChangeListener {

    private static final String CARD_CONNECT = "CONNECT";
    private static final String CARD_GAME = "GAME";

    private final ClientModel model;
    private final AppController appController;
    private final UserActionListener actionListener;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(cardLayout);
    private final ConnectPanel connectPanel;
    private final GamePanel gamePanel;
    private final LeaderboardDialog leaderboardDialog;
    private final ProfileDialog profileDialog;

    private final JMenuItem newGameItem = new JMenuItem("Новая игра...");
    private final JMenuItem saveGameItem = new JMenuItem("Сохранить партию");
    private final JMenuItem loadGameItem = new JMenuItem("Загрузить партию");
    private final JMenuItem logoutItem = new JMenuItem("Выйти из профиля");
    private final JMenuItem leaderboardItem = new JMenuItem("Таблица рекордов");
    private final JMenuItem profileItem = new JMenuItem("Статистика игрока");

    private GameStatus previousGameStatus = null;
    private int previousRows = -1;
    private int previousCols = -1;
    private boolean pendingProfileDialog = false;

    public MainFrame(ClientModel model, AppController appController, boolean mockMode) {
        super("Сапёр — Клиент");
        this.model = Objects.requireNonNull(model, "model must not be null");
        this.appController = Objects.requireNonNull(appController, "appController must not be null");
        this.actionListener = appController.getGameController();

        this.connectPanel = new ConnectPanel(mockMode, appController::connectAndLogin);
        this.gamePanel = new GamePanel(model, actionListener, this::openNewGameDialog);
        this.leaderboardDialog = new LeaderboardDialog(this, actionListener);
        this.profileDialog = new ProfileDialog(this);

        rootPanel.add(connectPanel, CARD_CONNECT);
        rootPanel.add(gamePanel, CARD_GAME);

        setJMenuBar(buildMenuBar());
        setContentPane(rootPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(380, 320));
        pack();
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                gamePanel.stopTimer();
                appController.close();
            }
        });

        updateMenuState(ConnectionState.DISCONNECTED);
        this.model.addPropertyChangeListener(this);
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu gameMenu = new JMenu("Игра");
        newGameItem.addActionListener(e -> openNewGameDialog());
        saveGameItem.addActionListener(e -> actionListener.onSave());
        loadGameItem.addActionListener(e -> actionListener.onLoad());
        logoutItem.addActionListener(e -> appController.logout());
        JMenuItem exitItem = new JMenuItem("Выход");
        exitItem.addActionListener(e -> {
            gamePanel.stopTimer();
            appController.close();
            dispose();
        });

        gameMenu.add(newGameItem);
        gameMenu.addSeparator();
        gameMenu.add(saveGameItem);
        gameMenu.add(loadGameItem);
        gameMenu.addSeparator();
        gameMenu.add(logoutItem);
        gameMenu.add(exitItem);

        JMenu recordsMenu = new JMenu("Рекорды");
        leaderboardItem.addActionListener(e -> {
            actionListener.onShowLeaderboard(leaderboardDialog.getSelectedDifficulty());
            leaderboardDialog.setVisible(true);
        });
        recordsMenu.add(leaderboardItem);

        JMenu profileMenu = new JMenu("Профиль");
        profileItem.addActionListener(e -> {
            pendingProfileDialog = true;
            actionListener.onShowProfile();
        });
        profileMenu.add(profileItem);

        menuBar.add(gameMenu);
        menuBar.add(recordsMenu);
        menuBar.add(profileMenu);
        return menuBar;
    }

    private void openNewGameDialog() {
        new NewGameDialog(this, actionListener).setVisible(true);
    }

    private void updateMenuState(ConnectionState state) {
        boolean loggedIn = state == ConnectionState.LOGGED_IN;
        newGameItem.setEnabled(loggedIn);
        saveGameItem.setEnabled(loggedIn);
        loadGameItem.setEnabled(loggedIn);
        logoutItem.setEnabled(loggedIn);
        leaderboardItem.setEnabled(loggedIn);
        profileItem.setEnabled(loggedIn);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        String prop = evt.getPropertyName();
        switch (prop) {
            case ClientModel.PROP_CONNECTION_STATE -> handleConnectionStateChange(model.getConnectionState());
            case ClientModel.PROP_GAME -> handleGameChange(model.getCurrentGame());
            case ClientModel.PROP_LEADERBOARD ->
                    leaderboardDialog.updateEntries(model.getLeaderboardDifficulty(), model.getLeaderboard());
            case ClientModel.PROP_PROFILE -> {
                profileDialog.updateProfile(model.getPlayerStats());
                if (pendingProfileDialog) {
                    pendingProfileDialog = false;
                    profileDialog.setVisible(true);
                }
            }
            case ClientModel.PROP_ERROR -> {
                String error = model.getLastError();
                if (error != null && !error.isBlank()) {
                    connectPanel.setBusy(false, error);
                    JOptionPane.showMessageDialog(this, error, "Ошибка", JOptionPane.ERROR_MESSAGE);
                }
            }
            default -> {
                // Остальные свойства обрабатываются в GamePanel
            }
        }
    }

    private void handleConnectionStateChange(ConnectionState state) {
        updateMenuState(state);
        if (state == ConnectionState.LOGGED_IN) {
            connectPanel.setBusy(false, " ");
            cardLayout.show(rootPanel, CARD_GAME);
        } else if (state == ConnectionState.DISCONNECTED) {
            previousGameStatus = null;
            connectPanel.setBusy(false, "Отключено");
            cardLayout.show(rootPanel, CARD_CONNECT);
        }
    }

    private void handleGameChange(GameDto game) {
        if (game == null) {
            previousGameStatus = null;
            previousRows = -1;
            previousCols = -1;
            return;
        }
        GameStatus newStatus = game.status();
        boolean justFinished = (newStatus == GameStatus.WON || newStatus == GameStatus.LOST)
                && previousGameStatus != newStatus;
        previousGameStatus = newStatus;

        boolean dimensionsChanged = game.rows() != previousRows || game.cols() != previousCols;
        previousRows = game.rows();
        previousCols = game.cols();

        if (dimensionsChanged && !isFullscreenOrMaximized()) {
            Dimension preferred = getPreferredSize();
            if (getWidth() < preferred.width || getHeight() < preferred.height) {
                pack();
            }
        }

        if (justFinished) {
            showGameFinishedDialog(game);
        }
    }

    private boolean isFullscreenOrMaximized() {
        if ((getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
            return true;
        }
        if (getGraphicsConfiguration() != null) {
            Rectangle screenBounds = getGraphicsConfiguration().getBounds();
            if (getWidth() >= screenBounds.width && getHeight() >= screenBounds.height) {
                return true;
            }
        }
        return false;
    }

    private void showGameFinishedDialog(GameDto game) {
        String title = game.status() == GameStatus.WON ? "Победа!" : "Поражение";
        StringBuilder sb = new StringBuilder();
        sb.append(game.status() == GameStatus.WON ? "Поздравляем! Вы открыли все безопасные клетки.\n" : "Вы подорвались на мине.\n");
        sb.append(String.format("Время: %.2f сек.\n", game.elapsedMillis() / 1000.0));
        sb.append("Очки: ").append(game.score());
        if (game.newRecord()) {
            sb.append("\n\n★ Новый рекорд! ★");
        }
        JOptionPane.showMessageDialog(
                this,
                sb.toString(),
                title,
                game.status() == GameStatus.WON ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE
        );
    }
}
