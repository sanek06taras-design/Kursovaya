package ru.course.minesweeper.client.net;

import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;

/**
 * Шлюз взаимодействия клиента с сервером (полиморфный: TCP-сокет или локальная заглушка).
 */
public interface ServerGateway extends AutoCloseable {

    /**
     * Устанавливает соединение с сервером.
     *
     * @param host адрес сервера
     * @param port порт сервера
     * @throws ServerException при ошибке подключения
     */
    void connect(String host, int port) throws ServerException;

    /**
     * Проверяет активность соединения.
     *
     * @return {@code true}, если соединение установлено
     */
    boolean isConnected();

    /**
     * Отправляет запрос и синхронно ожидает один ответ сервера.
     *
     * @param request запрос
     * @return ответ сервера
     * @throws ServerException при сетевой ошибке
     */
    Response send(Request request) throws ServerException;

    @Override
    void close();
}
