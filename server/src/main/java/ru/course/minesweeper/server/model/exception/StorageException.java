package ru.course.minesweeper.server.model.exception;

/**
 * Исключение ошибок файлового хранилища.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }

    public StorageException(String message) {
        super(message);
    }
}
