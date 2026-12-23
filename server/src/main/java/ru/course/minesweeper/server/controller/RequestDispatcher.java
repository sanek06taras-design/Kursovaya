package ru.course.minesweeper.server.controller;

import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.server.model.exception.GameException;
import ru.course.minesweeper.server.model.exception.StorageException;
import ru.course.minesweeper.server.net.ClientContext;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Диспетчер запросов на основе {@code Map<Class<? extends Request>, RequestHandler<?>>} без использования switch.
 */
public class RequestDispatcher {

    private static final Logger LOGGER = Logger.getLogger(RequestDispatcher.class.getName());

    private final Map<Class<? extends Request>, RequestHandler<?>> handlers = new HashMap<>();

    public RequestDispatcher(Collection<RequestHandler<?>> handlerList) {
        Objects.requireNonNull(handlerList, "handlerList must not be null");
        for (RequestHandler<?> handler : handlerList) {
            Objects.requireNonNull(handler, "handler must not be null");
            Class<? extends Request> type = Objects.requireNonNull(handler.requestType(), "requestType must not be null");
            if (handlers.put(type, handler) != null) {
                throw new IllegalArgumentException("Duplicate handler for request type: " + type.getName());
            }
        }
    }

    /**
     * Маршрутизирует запрос к соответствующему обработчику и преобразует исключения в {@link ErrorResponse}.
     *
     * @param request запрос клиента
     * @param ctx     контекст соединения
     * @return ответ сервера
     */
    public Response dispatch(Request request, ClientContext ctx) {
        if (request == null) {
            return new ErrorResponse(ErrorCode.INTERNAL, "Пустой запрос");
        }
        RequestHandler<?> rawHandler = handlers.get(request.getClass());
        if (rawHandler == null) {
            return new ErrorResponse(ErrorCode.INTERNAL, "Нет обработчика для " + request.getClass().getSimpleName());
        }
        try {
            return invokeTyped(rawHandler, request, ctx);
        } catch (GameException e) {
            return new ErrorResponse(e.getErrorCode(), e.getMessage());
        } catch (StorageException e) {
            LOGGER.log(Level.WARNING, "Storage error while handling " + request.getClass().getSimpleName(), e);
            return new ErrorResponse(ErrorCode.STORAGE_ERROR, e.getMessage());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Unexpected error while handling " + request.getClass().getSimpleName(), e);
            return new ErrorResponse(ErrorCode.INTERNAL, "Внутренняя ошибка сервера");
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends Request> Response invokeTyped(RequestHandler<T> handler, Request request, ClientContext ctx) {
        return handler.handle((T) request, ctx);
    }
}
