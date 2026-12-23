package ru.course.minesweeper.server.net;

import ru.course.minesweeper.common.protocol.ErrorCode;
import ru.course.minesweeper.common.protocol.Request;
import ru.course.minesweeper.common.protocol.Response;
import ru.course.minesweeper.common.protocol.response.ErrorResponse;
import ru.course.minesweeper.server.controller.RequestDispatcher;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Обработчик одного TCP-подключения клиента по схеме «1 запрос → 1 ответ».
 */
public class ClientHandler implements Runnable {

    public static final int SOCKET_TIMEOUT_MILLIS = 300_000;
    private static final Logger LOGGER = Logger.getLogger(ClientHandler.class.getName());

    private final Socket socket;
    private final RequestDispatcher dispatcher;
    private final ClientContext context = new ClientContext();

    public ClientHandler(Socket socket, RequestDispatcher dispatcher) {
        this.socket = Objects.requireNonNull(socket, "socket must not be null");
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher must not be null");
    }

    @Override
    public void run() {
        String remote = String.valueOf(socket.getRemoteSocketAddress());
        try (Socket clientSocket = this.socket) {
            clientSocket.setSoTimeout(SOCKET_TIMEOUT_MILLIS);

            // Обязательный порядок: сначала ObjectOutputStream + flush(), затем ObjectInputStream
            ObjectOutputStream out = new ObjectOutputStream(clientSocket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(clientSocket.getInputStream());
            in.setObjectInputFilter(SerializationFilters.protocolFilter());

            while (!Thread.currentThread().isInterrupted() && !clientSocket.isClosed()) {
                Object raw;
                try {
                    raw = in.readObject();
                } catch (EOFException | SocketTimeoutException | SocketException e) {
                    LOGGER.log(Level.FINE, "Client disconnected: " + remote, e);
                    break;
                } catch (ClassNotFoundException e) {
                    LOGGER.log(Level.WARNING, "Unknown class from client " + remote, e);
                    sendResponse(out, new ErrorResponse(ErrorCode.INTERNAL, "Неизвестный тип запроса"));
                    continue;
                }

                Response response;
                if (raw instanceof Request request) {
                    response = dispatcher.dispatch(request, context);
                } else {
                    response = new ErrorResponse(ErrorCode.INTERNAL, "Ожидался объект Request");
                }
                sendResponse(out, response);
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "I/O error on connection " + remote, e);
        } finally {
            context.clear();
        }
    }

    private void sendResponse(ObjectOutputStream out, Response response) throws IOException {
        out.writeObject(response);
        out.reset();
        out.flush();
    }
}
