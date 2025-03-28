package cis.strath;

import cis.strath.Common.Identity;
import cis.strath.Common.WhiteboardState;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IMessage;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

public class ClientManagerTest {
    private static final int NUM_THREADS = 3;
    private static final int OPERATIONS_PER_THREAD = 100;

    public static void main(String[] args) throws Exception {
        System.out.println("Testing with HashMap:");
        testMap(new HashMap<>());

        Thread.sleep(1000); // Brief pause between tests

        System.out.println("\nTesting with OurConcurrentHashMap:");
        testMap(new OurConcurrentHashMap<>());
    }

    @Test
    public void testHashMapConcurrency() throws InterruptedException {
        Map<InetSocketAddress, IClientConnection> map = new HashMap<>();
        TestResult result = testMap(map);

        System.out.println("HashMap Test Results:");
        System.out.println("All threads completed: " + result.completed);
        System.out.println("Total operations: " + result.totalOperations);
        System.out.println("Failed operations: " + result.failedOperations);
        System.out.println("Final map size: " + map.size());

        assertTrue(result.completed, "All threads should complete");
        assertEquals(0, result.failedOperations, "No operations should fail");
        assertEquals(NUM_THREADS * OPERATIONS_PER_THREAD, map.size(), "Map size should match total operations");
    }

    @Test
    public void testOurConcurrentHashMapConcurrency() throws InterruptedException {
        Map<InetSocketAddress, IClientConnection> map = new OurConcurrentHashMap<>();
        TestResult result = testMap(map);

        System.out.println("OurConcurrentHashMap Test Results:");
        System.out.println("All threads completed: " + result.completed);
        System.out.println("Total operations: " + result.totalOperations);
        System.out.println("Failed operations: " + result.failedOperations);
        System.out.println("Final map size: " + map.size());

        assertTrue(result.completed, "All threads should complete");
        assertEquals(0, result.failedOperations, "No operations should fail");
        assertEquals(NUM_THREADS * OPERATIONS_PER_THREAD, map.size(), "Map size should match total operations");
    }

    private static TestResult testMap(Map<InetSocketAddress, IClientConnection> map) throws InterruptedException {
        Thread[] threads = new Thread[NUM_THREADS];
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(NUM_THREADS);
        AtomicInteger totalOperations = new AtomicInteger(0);
        AtomicInteger failedOperations = new AtomicInteger(0);

        for (int t = 0; t < NUM_THREADS; t++) {
            final int threadId = t;
            threads[t] = new Thread(() -> {
                try {
                    startLatch.await(); // Wait for all threads to be ready
                    startLatch.await();

                    for (int i = 0; i < OPERATIONS_PER_THREAD; i++) {
                        try {
                            InetSocketAddress addr = new InetSocketAddress("localhost", 10000 + (threadId * 1000) + i);
                            map.put(addr, new MockClientConnection(addr));

                            map.forEach((key, value) -> {
                                if (!key.equals(value.getAddress())) {
                                    failedOperations.incrementAndGet();
                                }
                            });
                            totalOperations.incrementAndGet();
                        } catch (Exception e) {
                            failedOperations.incrementAndGet();
                            System.err.println("Thread " + threadId + " error: " + e.getMessage());
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    finishLatch.countDown();
                }
            });
            threads[t].start();
        }

        startLatch.countDown();

        try {
            boolean completed = finishLatch.await(5, TimeUnit.SECONDS);

            System.out.println("Test Results:");
            System.out.println("All threads completed: " + completed);
            System.out.println("Total operations: " + totalOperations.get());
            System.out.println("Failed operations: " + failedOperations.get());
            System.out.println("Final map size: " + map.size());
            System.out.println("Test " + (completed && failedOperations.get() == 0 ? "PASSED" : "FAILED"));
        } catch (InterruptedException e) {
            System.err.println("Test interrupted");
        }
        boolean completed = finishLatch.await(5, TimeUnit.SECONDS);

        return new TestResult(
                completed,
                totalOperations.get(),
                failedOperations.get(),
                map.size());
    }

    private static class MockClientConnection implements IClientConnection {
        private final WhiteboardState whiteboard = new WhiteboardState();
        private final InetSocketAddress address;

        public MockClientConnection(InetSocketAddress address) {
            this.address = address;
        }

        @Override
        public void disconnect() {
        }

        @Override
        public void sendMessage(Object message) {
        }

        @Override
        public Identity getIdentity() {
            return new Identity("Mock");
        }

        @Override
        public WhiteboardState getWhiteboard() {
            return whiteboard;
        }

        @Override
        public InetSocketAddress getAddress() {
            return address;
        }

        @Override
        public void sendMessage(IMessage message) throws IOException {
        }

        @Override
        public void run() {
        }
    }

    private static class TestResult {
        final boolean completed;
        final int totalOperations;
        final int failedOperations;
        final int finalMapSize;

        TestResult(boolean completed, int totalOperations, int failedOperations, int finalMapSize) {
            this.completed = completed;
            this.totalOperations = totalOperations;
            this.failedOperations = failedOperations;
            this.finalMapSize = finalMapSize;
        }
    }
}
