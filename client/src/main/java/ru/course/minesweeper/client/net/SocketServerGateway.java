package ru.course.minesweeper.client.net;

import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;

/**
 * TCP-реализация {@link ServerGateway} поверх {@link ObjectOutputStream}/{@link ObjectInputStream}.
 */
public class SocketServerGateway implements ServerGateway {

    public static final String FILTER_PATTERN = "ru.course.minesweeper.common.**;java.lang.*;java.util.*;!*";
    private static final int CONNECT_TIMEOUT_MILLIS = 5_000;
    private static final int READ_TIMEOUT_MILLIS = 30_000;

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    @Override
    public synchronized void connect(String host, int port) throws ServerException {
        close();
        try {
            Socket s = new Socket();
            s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MILLIS);
            s.setSoTimeout(READ_TIMEOUT_MILLIS);

            // Обязательный порядок: сначала ObjectOutputStream + flush(), затем ObjectInputStream
            ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
            oos.flush();
            ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(FILTER_PATTERN));

            this.socket = s;
            this.out = oos;
            this.in = ois;
        } catch (IOException e) {
            close();
            throw new ServerException("Не удалось подключиться к " + host + ":" + port + " (" + e.getMessage() + ")", e);
        }
    }

    @Override
    public synchronized boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    @Override
    public synchronized Response send(Request request) throws ServerException {
        Objects.requireNonNull(request, "request must not be null");
        if (!isConnected() || out == null || in == null) {
            throw new ServerException("Нет подключения к серверу");
        }
        try {
            out.writeObject(request);
            out.reset();
            out.flush();

            Object obj = in.readObject();
            if (obj instanceof Response response) {
                return response;
            }
            throw new ServerException("Получен некорректный ответ от сервера");
        } catch (IOException | ClassNotFoundException e) {
            close();
            throw new ServerException("Ошибка обмена с сервером: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized void close() {
        if (in != null) {
            try {
                in.close();
            } catch (IOException ignored) {
                // Игнорируем ошибку при закрытии уже оборванного потока
            }
            in = null;
        }
        if (out != null) {
            try {
                out.close();
            } catch (IOException ignored) {
                // Игнорируем ошибку при закрытии уже оборванного потока
            }
            out = null;
        }
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Игнорируем ошибку при закрытии сокета
            }
            socket = null;
        }
    }
}
