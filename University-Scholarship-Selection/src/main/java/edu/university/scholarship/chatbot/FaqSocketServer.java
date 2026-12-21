package edu.university.scholarship.chatbot;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class FaqSocketServer implements AutoCloseable {
    public static final int DEFAULT_PORT = 5051;
    private static final int MAX_QUESTION_LENGTH = 250;
    private static final int CLIENT_TIMEOUT_MILLIS = 3000;
    private static final Logger LOGGER = Logger.getLogger(FaqSocketServer.class.getName());

    private final ServerSocket serverSocket;
    private final Thread acceptThread;

    public FaqSocketServer(int port) throws IOException {
        // Bind to this computer only, so other devices cannot connect to the FAQ service.
        serverSocket = new ServerSocket(port, 20, InetAddress.getByName("127.0.0.1"));
        acceptThread = new Thread(this::acceptClients, "scholarship-faq-socket");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public int getPort() {
        return serverSocket.getLocalPort();
    }

    private void acceptClients() {
        while (!serverSocket.isClosed()) {
            Socket client;
            try {
                // Wait for a client, just like ServerSocket.accept() in the lab example.
                client = serverSocket.accept();
            } catch (SocketException ex) {
                if (!serverSocket.isClosed()) {
                    LOGGER.log(Level.SEVERE, "FAQ socket server stopped unexpectedly.", ex);
                }
                return;
            } catch (IOException ex) {
                LOGGER.log(Level.SEVERE, "FAQ socket server could not accept a client.", ex);
                return;
            }

            try (client) {
                client.setSoTimeout(CLIENT_TIMEOUT_MILLIS);
                respond(client);
            } catch (SocketTimeoutException ex) {
                LOGGER.log(Level.FINE, "FAQ socket client timed out.", ex);
            } catch (IOException ex) {
                LOGGER.log(Level.WARNING, "Unable to process an FAQ socket request.", ex);
            }
        }
    }

    private void respond(Socket client) throws IOException {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8));
        String question = reader.readLine();
        if (question == null) {
            return;
        }
        String answer = question.length() > MAX_QUESTION_LENGTH
                ? "Please keep your question to 250 characters or fewer."
                : FaqResponder.answer(question);
        writer.write(answer);
        writer.newLine();
        writer.flush();
    }

    @Override
    public void close() throws IOException {
        serverSocket.close();
        try {
            acceptThread.join(CLIENT_TIMEOUT_MILLIS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while stopping the FAQ socket server.", ex);
        }
    }
}
