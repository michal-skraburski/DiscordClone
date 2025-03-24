package cis.strath;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.net.InetSocketAddress;
import cis.strath.Common.Identity;
import cis.strath.Interface.IClientConnection;
import cis.strath.Common.WhiteboardState;
import cis.strath.Interface.IMessage;
import java.util.concurrent.atomic.AtomicInteger;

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

    private static void testMap(Map<InetSocketAddress, IClientConnection> map) {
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
    }
    
    private static class MockClientConnection implements IClientConnection {
        private final WhiteboardState whiteboard = new WhiteboardState();
        private final InetSocketAddress address;
        
        public MockClientConnection(InetSocketAddress address) {
            this.address = address;
        }
        
        @Override
        public void close() {}
        
        @Override
        public void sendMessage(Object message) {}
        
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
        public void sendMessage(IMessage message) throws IOException {}

        @Override
        public void run() {
        }
    }
}