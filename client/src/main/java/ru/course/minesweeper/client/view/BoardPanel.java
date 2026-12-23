package ru.course.minesweeper.client.view;

import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.common.dto.GameDto;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;

/**
 * Панель отрисовки игрового поля (размер клетки 28 px).
 * ЛКМ — открыть, ПКМ — флаг, средняя кнопка или двойной клик по числу — chord.
 */
public class BoardPanel extends JPanel {

    public static final int CELL_SIZE = 28;

    private final CellPainter painter = new CellPainter();
    private final UserActionListener actionListener;
    private GameDto game;

    public BoardPanel(UserActionListener actionListener) {
        this.actionListener = Objects.requireNonNull(actionListener, "actionListener must not be null");
        setPreferredSize(new Dimension(9 * CELL_SIZE, 9 * CELL_SIZE));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleMouseClick(e);
            }
        });
    }

    public void setGame(GameDto game) {
        this.game = game;
        if (game != null) {
            Dimension newSize = new Dimension(game.cols() * CELL_SIZE, game.rows() * CELL_SIZE);
            if (!newSize.equals(getPreferredSize())) {
                setPreferredSize(newSize);
                revalidate();
            }
        }
        repaint();
    }

    private void handleMouseClick(MouseEvent e) {
        if (game == null) {
            return;
        }
        int col = e.getX() / CELL_SIZE;
        int row = e.getY() / CELL_SIZE;
        if (row < 0 || row >= game.rows() || col < 0 || col >= game.cols()) {
            return;
        }

        if (SwingUtilities.isRightMouseButton(e)) {
            actionListener.onFlag(row, col);
        } else if (SwingUtilities.isMiddleMouseButton(e)) {
            actionListener.onChord(row, col);
        } else if (SwingUtilities.isLeftMouseButton(e)) {
            CellDto cell = game.cellAt(row, col);
            if (e.getClickCount() >= 2 && cell.state() == CellVisualState.OPENED && cell.adjacentMines() > 0) {
                actionListener.onChord(row, col);
            } else {
                actionListener.onOpen(row, col);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (game == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            for (int r = 0; r < game.rows(); r++) {
                for (int c = 0; c < game.cols(); c++) {
                    painter.paintCell(g2, game.cellAt(r, c), c * CELL_SIZE, r * CELL_SIZE, CELL_SIZE);
                }
            }
        } finally {
            g2.dispose();
        }
    }
}
