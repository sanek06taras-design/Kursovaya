package ru.course.minesweeper.server.model.board;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Случайная расстановка мин с гарантией безопасной зоны 3x3 вокруг первого клика.
 */
public class RandomMinePlacement implements MinePlacementStrategy {

    private final Random random;

    public RandomMinePlacement() {
        this(new Random());
    }

    public RandomMinePlacement(Random random) {
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    @Override
    public Set<Position> placeMines(int rows, int cols, int mines, Position safeCenter) {
        Objects.requireNonNull(safeCenter, "safeCenter must not be null");
        List<Position> candidates = new ArrayList<>(rows * cols);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (Math.abs(r - safeCenter.row()) <= 1 && Math.abs(c - safeCenter.col()) <= 1) {
                    continue;
                }
                candidates.add(new Position(r, c));
            }
        }
        if (mines > candidates.size()) {
            throw new IllegalArgumentException(
                    "Cannot place " + mines + " mines with only " + candidates.size() + " candidate cells"
            );
        }
        Collections.shuffle(candidates, random);
        return new LinkedHashSet<>(candidates.subList(0, mines));
    }
}
