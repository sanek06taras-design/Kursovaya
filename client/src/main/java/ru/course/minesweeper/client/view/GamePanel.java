package ru.course.minesweeper.client.view;

import ru.course.minesweeper.client.model.ClientModel;
import ru.course.minesweeper.common.dto.GameDto;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Objects;

/**
 * Главная игровая панель: {@link TopBar}, {@link BoardPanel} и статусная строка.
 */
public class GamePanel extends JPanel implements PropertyChangeListener {

    private final ClientModel model;
    private final TopBar topBar;
    private final BoardPanel boardPanel;
    private final JLabel statusLabel = new JLabel("Готово к игре");

    public GamePanel(ClientModel model, UserActionListener actionListener, Runnable onNewGameDialog) {
        this.model = Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(actionListener, "actionListener must not be null");
        Objects.requireNonNull(onNewGameDialog, "onNewGameDialog must not be null");

        setLayout(new BorderLayout());
        this.topBar = new TopBar(onNewGameDialog);
        this.boardPanel = new BoardPanel(actionListener);

        JPanel boardWrapper = new JPanel(new GridBagLayout());
        boardWrapper.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        boardWrapper.add(boardPanel);

        JScrollPane scrollPane = new JScrollPane(boardWrapper);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));

        add(topBar, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        this.model.addPropertyChangeListener(this);
    }

    public void stopTimer() {
        topBar.stopTimer();
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        String prop = evt.getPropertyName();
        if (ClientModel.PROP_GAME.equals(prop)) {
            GameDto game = model.getCurrentGame();
            topBar.update(game, model.getLastGameUpdateNanos());
            boardPanel.setGame(game);
            if (game != null) {
                statusLabel.setText(String.format(
                        "Сложность: %s | Ходов: %d | Статус: %s",
                        game.difficultyName(), game.moves(), game.status()
                ));
            }
        } else if (ClientModel.PROP_STATUS.equals(prop) && model.getStatusMessage() != null) {
            statusLabel.setText(model.getStatusMessage());
        }
    }
}
