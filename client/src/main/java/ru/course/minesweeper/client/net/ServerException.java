package ru.course.minesweeper.client.net;

/**
 * Исключение сетевого взаимодействия клиента с сервером.
 */
public class ServerException extends Exception {

    public ServerException(String message) {
        super(message);
    }

    public ServerException(String message, Throwable cause) {
        super(message, cause);
    }
}
