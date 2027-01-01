package edu.university.scholarship.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// Creates the background threads when Tomcat starts and shuts them down cleanly when Tomcat stops.
// - Ranking pool: CandidateRankingServlet ranks several batches at the same time.
// - Email thread: award and check emails are sent after the page has already answered the user.
@WebListener
public class RankingExecutorListener implements ServletContextListener {
    public static final String EXECUTOR_ATTRIBUTE = RankingExecutorListener.class.getName() + ".executor";
    public static final String EMAIL_EXECUTOR_ATTRIBUTE = RankingExecutorListener.class.getName() + ".email";

    private ExecutorService rankingPool;
    private ExecutorService emailThread;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        // Choose between 2 and 8 worker threads depending on the computer's CPU cores.
        int cpuCores = Runtime.getRuntime().availableProcessors();
        int threadCount = Math.max(2, Math.min(cpuCores, 8));

        rankingPool = Executors.newFixedThreadPool(threadCount, daemonThreads("scholarship-ranking-"));
        emailThread = Executors.newSingleThreadExecutor(daemonThreads("scholarship-email-"));
        event.getServletContext().setAttribute(EXECUTOR_ATTRIBUTE, rankingPool);
        event.getServletContext().setAttribute(EMAIL_EXECUTOR_ATTRIBUTE, emailThread);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        stop(rankingPool);
        stop(emailThread);
    }

    // Names each thread, so it is easy to find in the Tomcat log or a debugger.
    private static ThreadFactory daemonThreads(String namePrefix) {
        AtomicInteger threadNumber = new AtomicInteger(1);
        return task -> {
            Thread thread = new Thread(task, namePrefix + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
    }

    // Lets running tasks finish for up to 5 seconds, then interrupts them.
    private static void stop(ExecutorService executor) {
        if (executor == null) {
            return;
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
