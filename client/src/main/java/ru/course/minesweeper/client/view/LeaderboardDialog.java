package ru.course.minesweeper.client.view;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.dto.LeaderboardEntryDto;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Диалог таблицы рекордов с вкладками по рейтинговым сложностям и {@link JTable}.
 */
public class LeaderboardDialog extends JDialog {

    private static final String[] COLUMNS = {"Место", "Игрок", "Очки", "Время (с)", "Дата"};
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final List<DifficultyType> RANKED_TYPES = List.of(
            DifficultyType.BEGINNER,
            DifficultyType.INTERMEDIATE,
            DifficultyType.EXPERT
    );

    private final JTabbedPane tabbedPane = new JTabbedPane();
    private final Map<DifficultyType, DefaultTableModel> tableModels = new EnumMap<>(DifficultyType.class);

    public LeaderboardDialog(JFrame owner, UserActionListener actionListener) {
        super(owner, "Таблица рекордов", false);
        Objects.requireNonNull(actionListener, "actionListener must not be null");

        for (DifficultyType type : RANKED_TYPES) {
            DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            tableModels.put(type, tableModel);
            JTable table = new JTable(tableModel);
            table.setFillsViewportHeight(true);
            tabbedPane.addTab(type.getDisplayName(), new JScrollPane(table));
        }

        tabbedPane.addChangeListener(e -> {
            int idx = tabbedPane.getSelectedIndex();
            if (idx >= 0 && idx < RANKED_TYPES.size()) {
                actionListener.onShowLeaderboard(RANKED_TYPES.get(idx));
            }
        });

        JButton closeBtn = new JButton("Закрыть");
        closeBtn.addActionListener(e -> setVisible(false));
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(closeBtn);

        setLayout(new BorderLayout());
        add(tabbedPane, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(540, 340));
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * Обновляет таблицу записей для указанной сложности.
     *
     * @param type    сложность
     * @param entries список записей
     */
    public void updateEntries(DifficultyType type, List<LeaderboardEntryDto> entries) {
        DefaultTableModel tm = tableModels.get(type);
        if (tm == null) {
            return;
        }
        tm.setRowCount(0);
        for (LeaderboardEntryDto entry : entries) {
            tm.addRow(new Object[]{
                    entry.rank(),
                    entry.nickname(),
                    entry.score(),
                    String.format("%.2f", entry.timeMillis() / 1000.0),
                    DATE_FORMATTER.format(Instant.ofEpochMilli(entry.finishedAtEpochMs()))
            });
        }
    }

    public DifficultyType getSelectedDifficulty() {
        int idx = tabbedPane.getSelectedIndex();
        if (idx >= 0 && idx < RANKED_TYPES.size()) {
            return RANKED_TYPES.get(idx);
        }
        return DifficultyType.BEGINNER;
    }
}
