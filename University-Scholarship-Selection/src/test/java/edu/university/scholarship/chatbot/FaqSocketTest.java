package edu.university.scholarship.chatbot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

// Starts a real socket server on a free port (port 0), so it never clashes with the running portal.
public class FaqSocketTest {
    private FaqSocketServer server;

    @Before
    public void startServer() throws IOException {
        server = new FaqSocketServer(0);
    }

    @After
    public void stopServer() throws IOException {
        server.close();
    }

    @Test
    public void sendsAnswerOverTheSocket() throws IOException {
        assertEquals(FaqResponder.answer("How do I apply?"),
                FaqSocketClient.ask("How do I apply?", server.getPort()));
    }

    @Test
    public void rejectsQuestionsOver250Characters() throws IOException {
        assertTrue(FaqSocketClient.ask("a".repeat(251), server.getPort()).contains("250 characters"));
    }

    @Test
    public void answersManyClientsAtTheSameTime() throws Exception {
        ExecutorService clients = Executors.newFixedThreadPool(10);
        try {
            List<Future<String>> answers = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                answers.add(clients.submit(() -> FaqSocketClient.ask("contact", server.getPort())));
            }
            for (Future<String> answer : answers) {
                assertEquals(FaqResponder.answer("contact"), answer.get());
            }
        } finally {
            clients.shutdownNow();
        }
    }

    // With one thread, the silent client would block the server until its 3-second timeout.
    @Test(timeout = 2000)
    public void silentClientDoesNotBlockOthers() throws IOException {
        try (Socket silent = new Socket("127.0.0.1", server.getPort())) {
            assertTrue(silent.isConnected());
            assertEquals(FaqResponder.answer("contact"), FaqSocketClient.ask("contact", server.getPort()));
        }
    }

    @Test
    public void reportsAnErrorWhenTheServerIsStopped() throws IOException {
        int port = server.getPort();
        server.close();
        assertThrows(IOException.class, () -> FaqSocketClient.ask("contact", port));
    }
}
