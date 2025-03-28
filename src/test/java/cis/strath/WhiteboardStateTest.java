package cis.strath;

import cis.strath.Common.SafeWhiteboardState;
import cis.strath.Common.UnsafeWhiteboardState;
import cis.strath.Interface.IWhiteboardState;
import org.junit.jupiter.api.Test;
import java.awt.Color;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;

public class WhiteboardStateTest {
    private static final int TEST_WIDTH = 100;
    private static final int TEST_HEIGHT = 100;
    private static final int NUM_THREADS = 100;
    private static final int OPERATIONS_PER_THREAD = 1000;

    @Test
    public void testUnsafeWhiteboardRaceCondition() throws InterruptedException {
        IWhiteboardState whiteboard = new UnsafeWhiteboardState(TEST_WIDTH, TEST_HEIGHT);
        CountDownLatch latch = new CountDownLatch(NUM_THREADS);
        AtomicInteger totalOperations = new AtomicInteger(0);
        AtomicInteger failedOperations = new AtomicInteger(0);
        AtomicBoolean raceConditionDetected = new AtomicBoolean(false);

        for (int i = 0; i < NUM_THREADS; i++) {
            final int threadId = i;
            new Thread(() -> {
                try {
                    for (int j = 0; j < OPERATIONS_PER_THREAD; j++) {
                        int x = 50 + (j % 10);
                        int y = 50 + (j % 10);
                        Color color = new Color(threadId % 255, 0, 0);
                        
                        whiteboard.drawPixel(x, y, color);
                        Color readColor = whiteboard.getPixel(x, y);
                        
                        if (!color.equals(readColor)) {
                            raceConditionDetected.set(true);
                            failedOperations.incrementAndGet();
                        }
                        
                        totalOperations.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        latch.await();
        
        System.out.println("Unsafe Whiteboard Test Results:");
        System.out.println("Total operations: " + totalOperations.get());
        System.out.println("Failed operations: " + failedOperations.get());
        System.out.println("Race condition detected: " + raceConditionDetected.get());
        
        assertTrue(raceConditionDetected.get(), "Race condition should be detected in unsafe version");
    }

    @Test
    public void testSafeWhiteboardThreadSafety() throws InterruptedException {
        SafeWhiteboardState whiteboard = new SafeWhiteboardState(TEST_WIDTH, TEST_HEIGHT);
        CountDownLatch latch = new CountDownLatch(NUM_THREADS);
        AtomicInteger totalOperations = new AtomicInteger(0);
        AtomicInteger failedOperations = new AtomicInteger(0);
        AtomicBoolean raceConditionDetected = new AtomicBoolean(false);

        for (int i = 0; i < NUM_THREADS; i++) {
            final int threadId = i;
            new Thread(() -> {
                try {
                    for (int j = 0; j < OPERATIONS_PER_THREAD; j++) {
                        int x = 50 + (j % 10);
                        int y = 50 + (j % 10);
                        Color color = new Color(threadId % 255, 0, 0);
                        
                        if (!whiteboard.drawAndVerifyPixel(x, y, color)) {
                            raceConditionDetected.set(true);
                            failedOperations.incrementAndGet();
                        }
                        
                        totalOperations.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        latch.await();
        
        System.out.println("Safe Whiteboard Test Results:");
        System.out.println("Total operations: " + totalOperations.get());
        System.out.println("Failed operations: " + failedOperations.get());
        System.out.println("Race condition detected: " + raceConditionDetected.get());
        
        assertFalse(raceConditionDetected.get(), "No race conditions should be detected in safe version");
        assertEquals(0, failedOperations.get(), "No operations should fail in safe version");
    }
} 