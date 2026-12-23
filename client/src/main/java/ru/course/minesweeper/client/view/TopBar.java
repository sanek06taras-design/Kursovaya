package ru.course.minesweeper.client.view;

import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.GameDto;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Objects;

/**
 * Верхняя панель игры: счётчик оставшихся мин, кнопка новой игры и интерполированный таймер.
 */
public class TopBar extends JPanel {

    private final JLabel minesLabel = createCounterLabel("010");
    private final JLabel timerLabel = createCounterLabel("000");
    private final JButton newGameButton = new JButton("Новая игра");
    private final Timer uiTimer;

    private GameStatus currentStatus = GameStatus.NOT_STARTED;
    private long baseElapsedMillis = 0L;
    private long lastSyncNanos = 0L;

    public TopBar(Runnable onNewGameClicked) {
        Objects.requireNonNull(onNewGameClicked, "onNewGameClicked must not be null");
        setLayout(new BorderLayout(12, 0));
        setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        newGameButton.setFocusPainted(false);
        newGameButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        newGameButton.addActionListener(e -> onNewGameClicked.run());

        JPanel centerPanel = new JPanel();
        centerPanel.add(newGameButton);

        add(minesLabel, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        add(timerLabel, BorderLayout.EAST);

        this.uiTimer = new Timer(250, e -> refreshInterpolatedTime());
    }

    /**
     * Обновляет счётчики по последнему {@link GameDto} от сервера.
     *
     * @param game          состояние игры
     * @param lastSyncNanos метка времени получения ответа сервера
     */
    public void update(GameDto game, long lastSyncNanos) {
        if (game == null) {
            uiTimer.stop();
            minesLabel.setText("000");
            timerLabel.setText("000");
            newGameButton.setText("Новая игра");
            currentStatus = GameStatus.NOT_STARTED;
            return;
        }

        this.currentStatus = game.status();
        this.baseElapsedMillis = game.elapsedMillis();
        this.lastSyncNanos = lastSyncNanos;

        minesLabel.setText(formatCounter(game.minesLeft()));

        if (currentStatus == GameStatus.IN_PROGRESS) {
            newGameButton.setText("Новая игра");
            if (!uiTimer.isRunning()) {
                uiTimer.start();
            }
            refreshInterpolatedTime();
        } else {
            uiTimer.stop();
            timerLabel.setText(formatCounter((int) (baseElapsedMillis / 1000L)));
            if (currentStatus == GameStatus.WON) {
                newGameButton.setText("Победа! Ещё раз");
            } else if (currentStatus == GameStatus.LOST) {
                newGameButton.setText("Поражение! Ещё раз");
            } else {
                newGameButton.setText("Новая игра");
            }
        }
    }

    /**
     * Останавливает Swing-таймер при закрытии окна.
     */
    public void stopTimer() {
        uiTimer.stop();
    }

    private void refreshInterpolatedTime() {
        if (currentStatus != GameStatus.IN_PROGRESS) {
            return;
        }
        long localDeltaMs = Math.max(0L, (System.nanoTime() - lastSyncNanos) / 1_000_000L);
        long displaySeconds = (baseElapsedMillis + localDeltaMs) / 1000L;
        timerLabel.setText(formatCounter((int) displaySeconds));
    }

    private static JLabel createCounterLabel(String initial) {
        JLabel label = new JLabel(initial, SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(new Color(24, 26, 30));
        label.setForeground(new Color(240, 62, 62));
        label.setFont(new Font(Font.MONOSPACED, Font.BOLD, 22));
        label.setPreferredSize(new Dimension(76, 36));
        label.setBorder(BorderFactory.createLoweredBevelBorder());
        return label;
    }

    private static String formatCounter(int value) {
        int clamped = Math.max(-99, Math.min(999, value));
        if (clamped < 0) {
            return String.format("-%02d", Math.abs(clamped));
        }
        return String.format("%03d", clamped);
    }
}
