package edu.university.scholarship.chatbot;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public final class FaqSocketClient {
    private FaqSocketClient() {
    }

    public static String ask(String question) throws IOException {
        return ask(question, FaqSocketServer.DEFAULT_PORT);
    }

    static String ask(String question, int port) throws IOException {
        // Connect to the FAQ server on this computer.
        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.setSoTimeout(3000);
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            // Send one question, then wait for the server's one-line answer.
            writer.write(question);
            writer.newLine();
            writer.flush();

            String answer = reader.readLine();
            if (answer == null) {
                throw new IOException("The FAQ server closed without returning an answer.");
            }
            return answer;
        }
    }
}
