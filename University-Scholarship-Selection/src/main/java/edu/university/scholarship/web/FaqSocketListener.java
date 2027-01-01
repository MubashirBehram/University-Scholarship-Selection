package edu.university.scholarship.web;

import edu.university.scholarship.chatbot.FaqSocketServer;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebListener
public class FaqSocketListener implements ServletContextListener {
    private static final Logger LOGGER = Logger.getLogger(FaqSocketListener.class.getName());

    private FaqSocketServer server;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        try {
            // Start the socket server when Tomcat starts this web application.
            server = new FaqSocketServer(FaqSocketServer.DEFAULT_PORT);
        } catch (IOException ex) {
            // The rest of the portal still works. FaqChatServlet tells users the FAQ service is unavailable.
            LOGGER.log(Level.SEVERE, "Unable to start the local FAQ socket server on port "
                    + FaqSocketServer.DEFAULT_PORT + ".", ex);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (server == null) {
            return;
        }
        try {
            // Close ServerSocket so its waiting accept() call can finish.
            server.close();
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "Unable to shut down the FAQ socket server cleanly.", ex);
        }
    }
}
