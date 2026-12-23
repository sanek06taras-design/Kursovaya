package ru.course.minesweeper.client.view;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.dto.PlayerStatsDto;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Map;

/**
 * Диалог отображения статистики профиля игрока.
 */
public class ProfileDialog extends JDialog {

    private final JPanel infoPanel = new JPanel(new GridLayout(0, 1, 4, 6));

    public ProfileDialog(JFrame owner) {
        super(owner, "Профиль игрока", false);
        infoPanel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JButton closeBtn = new JButton("Закрыть");
        closeBtn.addActionListener(e -> setVisible(false));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(closeBtn);

        setLayout(new BorderLayout());
        add(infoPanel, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(340, 260);
        setLocationRelativeTo(owner);
    }

    /**
     * Заполняет диалог актуальными данными профиля.
     *
     * @param stats DTO статистики игрока
     */
    public void updateProfile(PlayerStatsDto stats) {
        infoPanel.removeAll();
        if (stats == null) {
            infoPanel.add(new JLabel("Нет данных профиля"));
        } else {
            double winRate = stats.gamesPlayed() == 0
                    ? 0.0
                    : (stats.gamesWon() * 100.0) / stats.gamesPlayed();
            infoPanel.add(new JLabel("Игрок: " + stats.nickname()));
            infoPanel.add(new JLabel("Сыграно партий: " + stats.gamesPlayed()));
            infoPanel.add(new JLabel("Побед: " + stats.gamesWon() + String.format(" (%.1f%%)", winRate)));
            infoPanel.add(new JLabel("Сохранённая партия: " + (stats.hasSavedGame() ? "есть" : "нет")));
            infoPanel.add(new JLabel("Лучшее время:"));
            Map<DifficultyType, Long> best = stats.bestTimeMillis();
            for (DifficultyType type : new DifficultyType[]{
                    DifficultyType.BEGINNER, DifficultyType.INTERMEDIATE, DifficultyType.EXPERT
            }) {
                Long ms = best.get(type);
                String formatted = ms == null ? "—" : String.format("%.2f с", ms / 1000.0);
                infoPanel.add(new JLabel("  • " + type.getDisplayName() + ": " + formatted));
            }
        }
        infoPanel.revalidate();
        infoPanel.repaint();
        pack();
    }
}
