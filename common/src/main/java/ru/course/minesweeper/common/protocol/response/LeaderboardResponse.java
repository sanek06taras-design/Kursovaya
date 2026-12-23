package ru.course.minesweeper.common.protocol.response;

import ru.course.minesweeper.common.DifficultyType;
import ru.course.minesweeper.common.dto.LeaderboardEntryDto;
import ru.course.minesweeper.common.protocol.Response;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Ответ с таблицей рекордов для выбранной сложности.
 */
public record LeaderboardResponse(DifficultyType type, List<LeaderboardEntryDto> entries) implements Response {
    @Serial
    private static final long serialVersionUID = 1L;

    public LeaderboardResponse {
        Objects.requireNonNull(type, "type must not be null");
        entries = entries == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(entries));
    }
}
