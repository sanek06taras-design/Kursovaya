package ru.course.minesweeper.common;

import org.junit.jupiter.api.Test;
import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.CellVisualState;
import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.common.dto.LeaderboardEntryDto;
import ru.course.minesweeper.common.dto.PlayerStatsDto;
import ru.course.minesweeper.common.protocol.response.GameResponse;
import ru.course.minesweeper.common.protocol.response.LeaderboardResponse;
import ru.course.minesweeper.common.protocol.response.ProfileResponse;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProtocolSerializationTest {

    private static final String FILTER_PATTERN = "ru.course.minesweeper.common.**;java.lang.*;java.util.*;!*";

    @Test
    void objectInputFilterAllowsArraysMapsAndLists() throws Exception {
        CellDto[] cells = new CellDto[]{
                new CellDto(CellVisualState.HIDDEN, 0),
                new CellDto(CellVisualState.OPENED, 2),
                new CellDto(CellVisualState.FLAGGED, 0),
                new CellDto(CellVisualState.OPENED, 0)
        };
        GameDto gameDto = new GameDto(
                GameStatus.IN_PROGRESS, "Новичок", 2, 2, 1, 0, 1500L, 1, 0, false, cells
        );
        PlayerStatsDto statsDto = new PlayerStatsDto(
                "Player_1", 5, 3, Map.of(DifficultyType.BEGINNER, 12000L), true
        );
        LeaderboardResponse leaderboardResponse = new LeaderboardResponse(
                DifficultyType.BEGINNER,
                List.of(new LeaderboardEntryDto(1, "Player_1", 980, 12000L, 1700000000000L))
        );

        GameResponse decodedGame = roundTrip(new GameResponse(gameDto), GameResponse.class);
        assertEquals(2, decodedGame.game().rows());
        assertEquals(CellVisualState.OPENED, decodedGame.game().cellAt(0, 1).state());
        assertEquals(2, decodedGame.game().cellAt(0, 1).adjacentMines());

        ProfileResponse decodedProfile = roundTrip(new ProfileResponse(statsDto), ProfileResponse.class);
        assertEquals("Player_1", decodedProfile.stats().nickname());
        assertEquals(12000L, decodedProfile.stats().bestTimeMillis().get(DifficultyType.BEGINNER));

        LeaderboardResponse decodedLeaderboard = roundTrip(leaderboardResponse, LeaderboardResponse.class);
        assertEquals(1, decodedLeaderboard.entries().size());
        assertEquals(980, decodedLeaderboard.entries().get(0).score());
    }

    @Test
    void gameDtoDefensivelyCopiesCellsArray() {
        CellDto[] original = new CellDto[]{
                new CellDto(CellVisualState.HIDDEN, 0),
                new CellDto(CellVisualState.HIDDEN, 0)
        };
        GameDto dto = new GameDto(GameStatus.NOT_STARTED, "Test", 1, 2, 1, 1, 0L, 0, 0, false, original);
        original[0] = new CellDto(CellVisualState.EXPLODED, 0);
        assertEquals(CellVisualState.HIDDEN, dto.cellAt(0, 0).state());

        CellDto[] copy = dto.cells();
        assertNotSame(original, copy);
        copy[0] = new CellDto(CellVisualState.MINE, 0);
        assertEquals(CellVisualState.HIDDEN, dto.cellAt(0, 0).state());
    }

    @Test
    void objectInputFilterRejectsDisallowedClass() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(new java.io.File("test.txt"));
        }
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(FILTER_PATTERN));
            assertThrows(java.io.InvalidClassException.class, ois::readObject);
        }
    }

    private <T> T roundTrip(T value, Class<T> type) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(value);
            oos.reset();
            oos.flush();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(FILTER_PATTERN));
            return type.cast(ois.readObject());
        }
    }
}
