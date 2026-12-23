package ru.course.minesweeper.server.storage;

import ru.course.minesweeper.server.model.exception.StorageException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Потокобезопасная атомарная запись и чтение сериализованных объектов в файловую систему.
 */
public class AtomicFileIO {

    private final ReentrantLock lock;

    public AtomicFileIO() {
        this(new ReentrantLock());
    }

    public AtomicFileIO(ReentrantLock lock) {
        this.lock = Objects.requireNonNull(lock, "lock must not be null");
    }

    /**
     * Безопасно строит путь внутри {@code baseDir} с защитой от path traversal.
     *
     * @param baseDir  корневая директория
     * @param fileName имя файла
     * @return нормализованный путь внутри {@code baseDir}
     */
    public Path resolveSafe(Path baseDir, String fileName) {
        Objects.requireNonNull(baseDir, "baseDir must not be null");
        Objects.requireNonNull(fileName, "fileName must not be null");
        Path normalizedBase = baseDir.toAbsolutePath().normalize();
        Path resolved = normalizedBase.resolve(fileName).normalize();
        if (!resolved.startsWith(normalizedBase) || resolved.equals(normalizedBase)) {
            throw new StorageException("Недопустимый путь файла: " + fileName);
        }
        return resolved;
    }

    /**
     * Атомарно сохраняет сериализуемый объект через временный файл и {@code ATOMIC_MOVE}.
     *
     * @param target целевой файл
     * @param object объект для сохранения
     */
    public void writeObject(Path target, Serializable object) {
        Objects.requireNonNull(target, "target must not be null");
        Objects.requireNonNull(object, "object must not be null");
        lock.lock();
        Path tempFile = null;
        try {
            Path parent = target.toAbsolutePath().normalize().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            tempFile = Files.createTempFile(parent, ".tmp-", ".ser");
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tempFile))) {
                out.writeObject(object);
                out.flush();
            }
            try {
                Files.move(tempFile, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
            }
            tempFile = null;
        } catch (IOException e) {
            throw new StorageException("Ошибка записи файла " + target.getFileName(), e);
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                    // Временный файл не удалось удалить после ошибки записи
                }
            }
            lock.unlock();
        }
    }

    /**
     * Считывает сериализованный объект указанного типа, если файл существует.
     *
     * @param target целевой файл
     * @param type   ожидаемый класс объекта
     * @param <T>    тип объекта
     * @return прочитанный объект или {@link Optional#empty()}
     */
    public <T> Optional<T> readObject(Path target, Class<T> type) {
        Objects.requireNonNull(target, "target must not be null");
        Objects.requireNonNull(type, "type must not be null");
        lock.lock();
        try {
            if (!Files.exists(target)) {
                return Optional.empty();
            }
            try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(target))) {
                Object obj = in.readObject();
                if (!type.isInstance(obj)) {
                    throw new StorageException("Неверный тип объекта в файле " + target.getFileName());
                }
                return Optional.of(type.cast(obj));
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new StorageException("Ошибка чтения файла " + target.getFileName(), e);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Удаляет файл, если он существует.
     *
     * @param target целевой файл
     */
    public void deleteIfExists(Path target) {
        Objects.requireNonNull(target, "target must not be null");
        lock.lock();
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            throw new StorageException("Ошибка удаления файла " + target.getFileName(), e);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Проверяет существование файла под блокировкой.
     *
     * @param target целевой файл
     * @return {@code true}, если файл существует
     */
    public boolean exists(Path target) {
        Objects.requireNonNull(target, "target must not be null");
        lock.lock();
        try {
            return Files.exists(target);
        } finally {
            lock.unlock();
        }
    }
}
