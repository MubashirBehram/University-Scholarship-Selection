package edu.university.scholarship.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// Creates a shared thread pool when Tomcat starts and shuts it down cleanly when Tomcat stops.
// CandidateRankingServlet uses this pool to rank multiple batches at the same time.
@WebListener
public class RankingExecutorListener implements ServletContextListener {
    public static final String EXECUTOR_ATTRIBUTE = RankingExecutorListener.class.getName() + ".executor";

    private ExecutorService executor;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        // Choose between 2 and 8 worker threads depending on the computer's CPU cores.
        int cpuCores = Runtime.getRuntime().availableProcessors();
        int threadCount = Math.max(2, Math.min(cpuCores, 8));

        AtomicInteger threadNumber = new AtomicInteger(1);
        ThreadFactory threadFactory = task -> {
            Thread thread = new Thread(task, "scholarship-ranking-" + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };

        executor = Executors.newFixedThreadPool(threadCount, threadFactory);
        event.getServletContext().setAttribute(EXECUTOR_ATTRIBUTE, executor);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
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
