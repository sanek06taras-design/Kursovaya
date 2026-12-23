package ru.course.minesweeper.server.mapper;

import ru.course.minesweeper.common.dto.CellDto;
import ru.course.minesweeper.common.dto.GameDto;
import ru.course.minesweeper.server.model.game.GameSession;

import java.util.Objects;

/**
 * Преобразователь игровой сессии сервера в сетевой {@link GameDto}.
 */
public class GameDtoMapper {

    /**
     * Формирует DTO из текущей игровой сессии без обращения к конкретным типам клеток.
     *
     * @param session игровая сессия
     * @return снимок состояния для клиента
     */
    public GameDto toDto(GameSession session) {
        Objects.requireNonNull(session, "session must not be null");
        synchronized (session) {
            CellDto[] cells = session.toCellDtos();
            return new GameDto(
                    session.getStatus(),
                    session.getDifficulty().getType().getDisplayName(),
                    session.getRows(),
                    session.getCols(),
                    session.getTotalMines(),
                    session.getMinesLeft(),
                    session.getElapsedMillis(),
                    session.getMoves(),
                    session.getScore(),
                    session.isNewRecord(),
                    cells
            );
        }
    }
}
