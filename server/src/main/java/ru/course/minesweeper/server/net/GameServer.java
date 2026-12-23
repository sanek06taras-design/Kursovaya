package ru.course.minesweeper.server.net;

import ru.course.minesweeper.server.controller.RequestDispatcher;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Многопоточный TCP-сервер игры «Сапёр» (один поток на клиента через cached thread pool).
 */
public class GameServer implements AutoCloseable {

    private static final Logger LOGGER = Logger.getLogger(GameServer.class.getName());

    private final int requestedPort;
    private final RequestDispatcher dispatcher;
    private final ExecutorService clientPool;
    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile ServerSocket serverSocket;
    private Thread acceptThread;

    public GameServer(int port, RequestDispatcher dispatcher) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Invalid port: " + port);
        }
        this.requestedPort = port;
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher must not be null");
        this.clientPool = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r);
            t.setName("minesweeper-client-" + t.getId());
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Открывает серверный сокет и запускает цикл приёма подключений в отдельном потоке.
     *
     * @throws IOException при ошибке открытия порта
     */
    public synchronized void startAsync() throws IOException {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        this.serverSocket = new ServerSocket(requestedPort);
        this.acceptThread = new Thread(this::acceptLoop, "minesweeper-accept");
        this.acceptThread.start();
        LOGGER.info("GameServer started on port " + serverSocket.getLocalPort());
    }

    /**
     * Открывает сокет и блокирует текущий поток до остановки сервера.
     *
     * @throws IOException при ошибке открытия порта
     */
    public void startBlocking() throws IOException {
        startAsync();
        Thread t = this.acceptThread;
        if (t != null) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                close();
            }
        }
    }

    public int getLocalPort() {
        ServerSocket ss = this.serverSocket;
        return ss != null ? ss.getLocalPort() : requestedPort;
    }

    private void acceptLoop() {
        while (running.get()) {
            try {
                Socket clientSocket = serverSocket.accept();
                clientPool.execute(new ClientHandler(clientSocket, dispatcher));
            } catch (SocketException e) {
                if (running.get()) {
                    LOGGER.log(Level.WARNING, "Server socket error", e);
                }
                break;
            } catch (IOException e) {
                if (running.get()) {
                    LOGGER.log(Level.WARNING, "Failed to accept client connection", e);
                }
            }
        }
    }

    @Override
    public synchronized void close() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        ServerSocket ss = this.serverSocket;
        if (ss != null) {
            try {
                ss.close();
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "Error closing server socket", e);
            }
        }
        clientPool.shutdownNow();
        try {
            clientPool.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        LOGGER.info("GameServer stopped");
    }
}
