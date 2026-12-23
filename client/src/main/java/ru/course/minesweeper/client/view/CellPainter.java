package ru.course.minesweeper.client.view;

import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Отрисовщик клеток поля средствами Java 2D без использования внешних изображений.
 */
public class CellPainter {

    private static final Color COLOR_HIDDEN_BG = new Color(198, 204, 212);
    private static final Color COLOR_HIDDEN_LIGHT = new Color(242, 245, 248);
    private static final Color COLOR_HIDDEN_DARK = new Color(128, 136, 148);
    private static final Color COLOR_OPENED_BG = new Color(230, 233, 238);
    private static final Color COLOR_OPENED_BORDER = new Color(185, 190, 198);
    private static final Color COLOR_EXPLODED_BG = new Color(225, 62, 62);
    private static final Color COLOR_FLAG_RED = new Color(214, 38, 38);

    private static final Color[] NUMBER_COLORS = {
            Color.BLACK,
            new Color(25, 85, 210),   // 1
            new Color(26, 132, 46),   // 2
            new Color(210, 36, 36),   // 3
            new Color(18, 26, 132),   // 4
            new Color(138, 24, 24),   // 5
            new Color(14, 128, 132),  // 6
            new Color(32, 32, 32),    // 7
            new Color(102, 102, 102)  // 8
    };

    private static final Font NUMBER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);

    /**
     * Рисует одну клетку в указанном прямоугольнике.
     *
     * @param g2   контекст Graphics2D
     * @param cell DTO клетки
     * @param x    координата X верхнего левого угла
     * @param y    координата Y верхнего левого угла
     * @param size размер стороны клетки в пикселях
     */
    public void paintCell(Graphics2D g2, CellDto cell, int x, int y, int size) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        CellVisualState state = cell.state();
        switch (state) {
            case HIDDEN -> drawRaisedTile(g2, x, y, size);
            case FLAGGED -> {
                drawRaisedTile(g2, x, y, size);
                drawFlag(g2, x, y, size);
            }
            case OPENED -> {
                drawFlatTile(g2, x, y, size, COLOR_OPENED_BG);
                if (cell.adjacentMines() > 0) {
                    drawNumber(g2, x, y, size, cell.adjacentMines());
                }
            }
            case MINE -> {
                drawFlatTile(g2, x, y, size, COLOR_OPENED_BG);
                drawMine(g2, x, y, size);
            }
            case EXPLODED -> {
                drawFlatTile(g2, x, y, size, COLOR_EXPLODED_BG);
                drawMine(g2, x, y, size);
            }
            case WRONG_FLAG -> {
                drawFlatTile(g2, x, y, size, COLOR_OPENED_BG);
                drawFlag(g2, x, y, size);
                drawCross(g2, x, y, size);
            }
        }
    }

    private void drawRaisedTile(Graphics2D g2, int x, int y, int size) {
        g2.setColor(COLOR_HIDDEN_BG);
        g2.fillRect(x, y, size, size);

        g2.setColor(COLOR_HIDDEN_LIGHT);
        g2.fillRect(x, y, size, 2);
        g2.fillRect(x, y, 2, size);

        g2.setColor(COLOR_HIDDEN_DARK);
        g2.fillRect(x, y + size - 2, size, 2);
        g2.fillRect(x + size - 2, y, 2, size);
    }

    private void drawFlatTile(Graphics2D g2, int x, int y, int size, Color bg) {
        g2.setColor(bg);
        g2.fillRect(x, y, size, size);
        g2.setColor(COLOR_OPENED_BORDER);
        g2.drawRect(x, y, size - 1, size - 1);
    }

    private void drawNumber(Graphics2D g2, int x, int y, int size, int number) {
        g2.setFont(NUMBER_FONT);
        g2.setColor(NUMBER_COLORS[Math.min(number, NUMBER_COLORS.length - 1)]);
        String text = Integer.toString(number);
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (size - fm.stringWidth(text)) / 2;
        int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, tx, ty);
    }

    private void drawFlag(Graphics2D g2, int x, int y, int size) {
        int poleX = x + size / 2;
        int topY = y + 5;
        int bottomY = y + size - 6;

        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(poleX, topY, poleX, bottomY);
        g2.fillRect(poleX - 5, bottomY - 1, 11, 3);

        g2.setColor(COLOR_FLAG_RED);
        int[] xs = {poleX, poleX - 9, poleX};
        int[] ys = {topY, topY + 5, topY + 10};
        g2.fillPolygon(xs, ys, 3);
    }

    private void drawMine(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        int r = size / 4;

        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(cx - r - 3, cy, cx + r + 3, cy);
        g2.drawLine(cx, cy - r - 3, cx, cy + r + 3);
        g2.drawLine(cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1);
        g2.drawLine(cx - r - 1, cy + r + 1, cx + r + 1, cy - r - 1);

        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        g2.setColor(Color.WHITE);
        g2.fillOval(cx - r / 2, cy - r / 2, 3, 3);
    }

    private void drawCross(Graphics2D g2, int x, int y, int size) {
        g2.setColor(COLOR_FLAG_RED);
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawLine(x + 4, y + 4, x + size - 5, y + size - 5);
        g2.drawLine(x + size - 5, y + 4, x + 4, y + size - 5);
    }
}
