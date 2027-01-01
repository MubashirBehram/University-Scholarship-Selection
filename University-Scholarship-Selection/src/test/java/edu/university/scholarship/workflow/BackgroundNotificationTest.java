package edu.university.scholarship.workflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Test;

// Award emails must not make staff wait, and a failed email must not stop the other observers.
public class BackgroundNotificationTest {
    private final ExecutorService background = Executors.newSingleThreadExecutor();

    @After
    public void stopThread() {
        background.shutdownNow();
    }

    @Test
    public void runsObserverOnAnotherThread() throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<String> threadName = new AtomicReference<>();
        facade(run -> {
            threadName.set(Thread.currentThread().getName());
            done.countDown();
        }).notifyObservers(observer -> observer.onAwardsConfirmed(7));

        assertTrue(done.await(2, TimeUnit.SECONDS));
        assertNotEquals(Thread.currentThread().getName(), threadName.get());
    }

    @Test
    public void keepsGoingWhenOneObserverFails() throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Long> received = new AtomicReference<>();
        RunListener failing = run -> {
            throw new IllegalStateException("mail server is down");
        };
        facade(failing, run -> {
            received.set(run);
            done.countDown();
        }).notifyObservers(observer -> observer.onAwardsConfirmed(7));

        assertTrue(done.await(2, TimeUnit.SECONDS));
        assertEquals(Long.valueOf(7), received.get());
    }

    @Test
    public void doesNotThrowWhenTheServerIsStopping() {
        background.shutdown();
        facade(run -> { }).notifyObservers(observer -> observer.onAwardsConfirmed(7));
    }

    @Test
    public void waitsForTheObserverWhenAWaitingTimeIsSet() {
        AtomicReference<Long> received = new AtomicReference<>();
        RunListener slow = run -> {
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            received.set(run);
        };
        new ScholarshipSelectionFacade(background, List.of(slow), 5)
                .notifyObservers(observer -> observer.onAwardsConfirmed(7));

        assertEquals(Long.valueOf(7), received.get());
    }

    // SelectionObserver has two methods. This short form covers the one these tests use.
    private interface RunListener extends SelectionObserver {
        @Override
        default void onCheckPrepared(long candidateId) {
        }
    }

    private ScholarshipSelectionFacade facade(RunListener... observers) {
        return new ScholarshipSelectionFacade(background, List.of(observers), 0);
    }
}
