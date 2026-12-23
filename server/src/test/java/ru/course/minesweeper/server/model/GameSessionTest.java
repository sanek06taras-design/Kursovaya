package ru.course.minesweeper.server.model;

import org.junit.jupiter.api.Test;
import ru.course.minesweeper.common.GameStatus;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.server.mapper.GameDtoMapper;
import ru.course.minesweeper.server.model.board.MinePlacementStrategy;
import ru.course.minesweeper.server.model.board.Position;
import ru.course.minesweeper.server.model.board.RandomMinePlacement;
import ru.course.minesweeper.server.model.difficulty.BeginnerDifficulty;
import ru.course.minesweeper.server.model.difficulty.CustomDifficulty;
import ru.course.minesweeper.server.model.difficulty.Difficulty;
import ru.course.minesweeper.server.model.difficulty.ExpertDifficulty;
import ru.course.minesweeper.server.model.difficulty.IntermediateDifficulty;
import ru.course.minesweeper.server.model.exception.GameFinishedException;
import ru.course.minesweeper.server.model.exception.InvalidMoveException;
import ru.course.minesweeper.server.model.game.GameSession;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSessionTest {

    private final GameDtoMapper mapper = new GameDtoMapper();

    @Test
    void exactMineCountForEveryDifficulty() {
        List<Difficulty> difficulties = List.of(
                new BeginnerDifficulty(),
                new IntermediateDifficulty(),
                new ExpertDifficulty(),
                new CustomDifficulty(6, 7, 8)
        );
        for (Difficulty difficulty : difficulties) {
            RandomMinePlacement placement = new RandomMinePlacement(new Random(42L));
            Set<Position> mines = placement.placeMines(
                    difficulty.getRows(), difficulty.getCols(), difficulty.getMines(), new Position(2, 2)
            );
            assertEquals(difficulty.getMines(), mines.size());
        }
    }

    @Test
    void firstClickAnd3x3NeighborhoodAreAlwaysSafeAcross200Seeds() {
        Difficulty difficulty = new BeginnerDifficulty();
        Position click = new Position(4, 4);
        for (long seed = 0; seed < 200; seed++) {
            RandomMinePlacement strategy = new RandomMinePlacement(new Random(seed));
            Set<Position> mines = strategy.placeMines(
                    difficulty.getRows(), difficulty.getCols(), difficulty.getMines(), click
            );
            assertEquals(difficulty.getMines(), mines.size());
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    Position neighbor = new Position(click.row() + dr, click.col() + dc);
                    assertTrue(!mines.contains(neighbor), "Mine placed in 3x3 safe zone for seed=" + seed);
                }
            }

            GameSession session = new GameSession(difficulty, new RandomMinePlacement(new Random(seed)));
            session.openCell(click.row(), click.col());
            GameDto dto = mapper.toDto(session);
            assertNotEquals(GameStatus.LOST, dto.status());
            assertEquals(CellVisualState.OPENED, dto.cellAt(click.row(), click.col()).state());
            assertEquals(0, dto.cellAt(click.row(), click.col()).adjacentMines());
        }
    }

    @Test
    void cascadeOpensConnectedEmptyRegionAndBorderNumbers() {
        // 5x5 поле, мины только в правом нижнем углу (4,3) и (4,4)
        MinePlacementStrategy fixed = (r, c, m, safe) -> Set.of(new Position(4, 3), new Position(4, 4));
        GameSession session = new GameSession(new CustomDifficulty(5, 5, 2), fixed);

        session.openCell(0, 0);
        GameDto dto = mapper.toDto(session);

        assertEquals(GameStatus.WON, dto.status());
        // Все 23 безопасные клетки должны быть открыты, обе мины автоматически помечены флагом
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                CellDto cell = dto.cellAt(r, c);
                if (r == 4 && (c == 3 || c == 4)) {
                    assertEquals(CellVisualState.FLAGGED, cell.state());
                } else {
                    assertEquals(CellVisualState.OPENED, cell.state());
                }
            }
        }
        assertEquals(0, dto.minesLeft());
        assertEquals(2, dto.cellAt(3, 3).adjacentMines());
        assertEquals(1, dto.cellAt(3, 2).adjacentMines());
    }

    @Test
    void flagBlocksOpeningToggleRemovesAndFlagsBeforeFirstClickArePreserved() {
        MinePlacementStrategy fixed = (r, c, m, safe) -> Set.of(new Position(4, 4));
        GameSession session = new GameSession(new CustomDifficulty(5, 5, 1), fixed);

        // Ставим флаг до первого клика на (0,0) и на (4,4)
        session.toggleFlag(0, 0);
        session.toggleFlag(4, 4);
        assertEquals(GameStatus.NOT_STARTED, session.getStatus());

        // Открытие по флагу заблокировано
        session.openCell(0, 0);
        assertEquals(GameStatus.NOT_STARTED, session.getStatus());
        assertEquals(CellVisualState.FLAGGED, mapper.toDto(session).cellAt(0, 0).state());

        // Снимаем флаг с (0,0) и делаем первый клик
        session.toggleFlag(0, 0);
        session.openCell(0, 0);

        GameDto dto = mapper.toDto(session);
        // Флаг на (4,4) сохранился и победа достигнута каскадом
        assertEquals(CellVisualState.FLAGGED, dto.cellAt(4, 4).state());
        assertEquals(GameStatus.WON, dto.status());
    }

    @Test
    void chordValidOpensNeighborsAndInvalidFlagCausesExplosion() {
        // 5x5 поле, мины в (0,4) и (4,4)
        MinePlacementStrategy fixed = (r, c, m, safe) -> Set.of(new Position(0, 4), new Position(4, 4));

        // 1) Верный chord:
        // Клик на числовую клетку (1,3) (сосед мины (0,4)) — открывает только (1,3), игра остаётся IN_PROGRESS
        GameSession winSession = new GameSession(new CustomDifficulty(5, 5, 2), fixed);
        winSession.openCell(1, 3);
        assertEquals(GameStatus.IN_PROGRESS, winSession.getStatus());

        // Проверим, что мины не раскрыты в DTO во время IN_PROGRESS
        GameDto inProgressDto = mapper.toDto(winSession);
        for (CellDto cell : inProgressDto.cells()) {
            assertNotEquals(CellVisualState.MINE, cell.state());
            assertNotEquals(CellVisualState.EXPLODED, cell.state());
            assertNotEquals(CellVisualState.WRONG_FLAG, cell.state());
        }

        // Ставим верный флаг на (0,4) и делаем chord на (1,3) (там число 1)
        winSession.toggleFlag(0, 4);
        winSession.chord(1, 3);
        GameDto afterGoodChord = mapper.toDto(winSession);
        assertEquals(CellVisualState.OPENED, afterGoodChord.cellAt(0, 3).state());
        assertEquals(CellVisualState.OPENED, afterGoodChord.cellAt(1, 4).state());

        // 2) Неверный chord (флаг поставлен не туда -> взрыв):
        GameSession loseSession = new GameSession(new CustomDifficulty(5, 5, 2), fixed);
        loseSession.openCell(1, 3);
        // Ставим НЕВЕРНЫЙ флаг на (1,4) вместо (0,4)
        loseSession.toggleFlag(1, 4);
        loseSession.chord(1, 3);

        GameDto lostDto = mapper.toDto(loseSession);
        assertEquals(GameStatus.LOST, lostDto.status());
        assertEquals(CellVisualState.EXPLODED, lostDto.cellAt(0, 4).state());
        assertEquals(CellVisualState.MINE, lostDto.cellAt(4, 4).state());
        assertEquals(CellVisualState.WRONG_FLAG, lostDto.cellAt(1, 4).state());
    }

    @Test
    void moveAfterGameFinishedThrowsGameFinishedException() {
        MinePlacementStrategy fixed = (r, c, m, safe) -> Set.of(new Position(4, 4));
        GameSession session = new GameSession(new CustomDifficulty(5, 5, 1), fixed);
        session.openCell(0, 0);
        assertEquals(GameStatus.WON, session.getStatus());

        assertThrows(GameFinishedException.class, () -> session.openCell(0, 1));
        assertThrows(GameFinishedException.class, () -> session.toggleFlag(0, 1));
        assertThrows(GameFinishedException.class, () -> session.chord(0, 1));
    }

    @Test
    void outOfBoundsThrowsInvalidMoveException() {
        GameSession session = new GameSession(new BeginnerDifficulty(), new RandomMinePlacement(new Random(1L)));
        assertThrows(InvalidMoveException.class, () -> session.openCell(-1, 0));
        assertThrows(InvalidMoveException.class, () -> session.openCell(0, 9));
        assertThrows(InvalidMoveException.class, () -> session.toggleFlag(9, 0));
        assertThrows(InvalidMoveException.class, () -> session.chord(0, -1));
    }

    @Test
    void dtoNeverExposesMinesBeforeGameEnd() {
        MinePlacementStrategy fixed = (r, c, m, safe) -> Set.of(new Position(0, 4), new Position(4, 4));
        GameSession session = new GameSession(new CustomDifficulty(5, 5, 2), fixed);

        GameDto notStarted = mapper.toDto(session);
        for (CellDto cell : notStarted.cells()) {
            assertEquals(CellVisualState.HIDDEN, cell.state());
        }

        // Открываем числовую клетку (1,3), чтобы игра осталась в IN_PROGRESS
        session.openCell(1, 3);
        GameDto inProgress = mapper.toDto(session);
        assertEquals(GameStatus.IN_PROGRESS, inProgress.status());
        assertEquals(CellVisualState.HIDDEN, inProgress.cellAt(0, 4).state());
        assertEquals(CellVisualState.HIDDEN, inProgress.cellAt(4, 4).state());
        assertEquals(0, inProgress.cellAt(0, 4).adjacentMines());
    }
}
