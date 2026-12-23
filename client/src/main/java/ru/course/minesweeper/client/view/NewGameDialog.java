package ru.course.minesweeper.client.view;

import ru.course.minesweeper.common.DifficultyType;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Objects;

/**
 * Диалог выбора уровня сложности новой партии (включая пользовательские параметры).
 */
public class NewGameDialog extends JDialog {

    private final JRadioButton beginnerBtn = new JRadioButton("Новичок (9x9, 10 мин)", true);
    private final JRadioButton intermediateBtn = new JRadioButton("Любитель (16x16, 40 мин)");
    private final JRadioButton expertBtn = new JRadioButton("Профессионал (16x30, 99 мин)");
    private final JRadioButton customBtn = new JRadioButton("Пользовательский");

    private final JSpinner rowsSpinner = new JSpinner(new SpinnerNumberModel(10, 5, 24, 1));
    private final JSpinner colsSpinner = new JSpinner(new SpinnerNumberModel(10, 5, 30, 1));
    private final SpinnerNumberModel minesModel = new SpinnerNumberModel(15, 1, 91, 1);
    private final JSpinner minesSpinner = new JSpinner(minesModel);
    private final JLabel minesLabel = new JLabel("Мины (1..91):");

    public NewGameDialog(JFrame owner, UserActionListener actionListener) {
        super(owner, "Новая игра", true);
        Objects.requireNonNull(actionListener, "actionListener must not be null");

        ButtonGroup group = new ButtonGroup();
        group.add(beginnerBtn);
        group.add(intermediateBtn);
        group.add(expertBtn);
        group.add(customBtn);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(4, 4, 4, 4);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        form.add(beginnerBtn, gbc);

        gbc.gridy = 1;
        form.add(intermediateBtn, gbc);

        gbc.gridy = 2;
        form.add(expertBtn, gbc);

        gbc.gridy = 3;
        form.add(customBtn, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 4;
        gbc.gridx = 0;
        form.add(new JLabel("Строки (5..24):"), gbc);
        gbc.gridx = 1;
        form.add(rowsSpinner, gbc);

        gbc.gridy = 5;
        gbc.gridx = 0;
        form.add(new JLabel("Столбцы (5..30):"), gbc);
        gbc.gridx = 1;
        form.add(colsSpinner, gbc);

        gbc.gridy = 6;
        gbc.gridx = 0;
        form.add(minesLabel, gbc);
        gbc.gridx = 1;
        form.add(minesSpinner, gbc);

        Runnable updateMinesLimit = () -> {
            int r = (Integer) rowsSpinner.getValue();
            int c = (Integer) colsSpinner.getValue();
            int maxMines = Math.max(1, r * c - 9);
            minesLabel.setText("Мины (1.." + maxMines + "):");
            minesModel.setMaximum(maxMines);
            if ((Integer) minesModel.getValue() > maxMines) {
                minesModel.setValue(maxMines);
            }
        };
        rowsSpinner.addChangeListener(e -> updateMinesLimit.run());
        colsSpinner.addChangeListener(e -> updateMinesLimit.run());
        updateMinesLimit.run();

        Runnable toggleCustom = () -> {
            boolean enabled = customBtn.isSelected();
            rowsSpinner.setEnabled(enabled);
            colsSpinner.setEnabled(enabled);
            minesSpinner.setEnabled(enabled);
        };
        beginnerBtn.addActionListener(e -> toggleCustom.run());
        intermediateBtn.addActionListener(e -> toggleCustom.run());
        expertBtn.addActionListener(e -> toggleCustom.run());
        customBtn.addActionListener(e -> toggleCustom.run());
        toggleCustom.run();

        JButton startBtn = new JButton("Начать");
        startBtn.addActionListener(e -> {
            DifficultyType selected = selectedType();
            int r = (Integer) rowsSpinner.getValue();
            int c = (Integer) colsSpinner.getValue();
            int m = (Integer) minesSpinner.getValue();
            actionListener.onNewGame(selected, r, c, m);
            dispose();
        });
        JButton cancelBtn = new JButton("Отмена");
        cancelBtn.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(startBtn);
        buttons.add(cancelBtn);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private DifficultyType selectedType() {
        if (intermediateBtn.isSelected()) {
            return DifficultyType.INTERMEDIATE;
        }
        if (expertBtn.isSelected()) {
            return DifficultyType.EXPERT;
        }
        if (customBtn.isSelected()) {
            return DifficultyType.CUSTOM;
        }
        return DifficultyType.BEGINNER;
    }
}
