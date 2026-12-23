package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.server.net.ClientContext;

/**
 * Полиморфный обработчик конкретного типа запроса протокола.
 *
 * @param <T> тип запроса
 */
public interface RequestHandler<T extends Request> {

    /**
     * Класс запроса, который обрабатывает данный обработчик.
     *
     * @return класс запроса
     */
    Class<T> requestType();

    /**
     * Обрабатывает запрос в контексте клиентского соединения.
     *
     * @param req запрос
     * @param ctx контекст соединения
     * @return ответ сервера
     */
    Response handle(T req, ClientContext ctx);
}
