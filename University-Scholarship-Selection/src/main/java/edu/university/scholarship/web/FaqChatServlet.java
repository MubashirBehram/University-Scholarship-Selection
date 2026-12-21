package edu.university.scholarship.web;

import edu.university.scholarship.chatbot.FaqSocketClient;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/faq-chat")
public class FaqChatServlet extends HttpServlet {
    private static final int MAX_QUESTION_LENGTH = 250;
    private static final Logger LOGGER = Logger.getLogger(FaqChatServlet.class.getName());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());

        // 1. Verify CSRF token so requests must come from our own page.
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please reload the page.");
            return;
        }

        // 2. Read and clean the question (remove line breaks so the 1-line TCP protocol stays intact).
        String question = Web.parameter(request, "question")
                .replace('\r', ' ')
                .replace('\n', ' ')
                .trim();

        if (question.isEmpty() || question.length() > MAX_QUESTION_LENGTH) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Enter a question of 1 to 250 characters.");
            return;
        }

        // 3. Forward the question to the local TCP socket server and return its answer.
        try {
            String answer = FaqSocketClient.ask(question);
            response.setContentType("text/plain;charset=UTF-8");
            response.setHeader("Cache-Control", "no-store");
            response.getWriter().write(answer);
        } catch (IOException ex) {
            LOGGER.log(Level.WARNING, "Unable to contact the local FAQ socket server.", ex);
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "The FAQ service is temporarily unavailable. Please try again.");
        }
    }
}
