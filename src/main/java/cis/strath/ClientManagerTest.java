package cis.strath;

import java.io.IOException;
import java.net.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientManager;

public class ClientManagerTest {
    private static final int SERVER_PORT = 1234;
    private static final int NUM_CLIENTS = 100;
    private static final int NUM_THREADS = 10;
    private static volatile boolean serverRunning = true;
    private static final AtomicInteger successCount = new AtomicInteger(0);

    public static void main(String[] args) throws Exception {
        IChat chat = new Chat();
        IClientManager clientManager = new BadClientManager(chat);

        new Thread(() -> {
            try (ServerSocket server = new ServerSocket(SERVER_PORT)) {
                System.out.println("Test server started on port " + SERVER_PORT);
                while (serverRunning) {
                    try {
                        server.accept();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();

        Thread.sleep(500);

        CountDownLatch latch = new CountDownLatch(NUM_THREADS);
        for (int t = 0; t < NUM_THREADS; t++) {
            final int threadId = t;
            new Thread(() -> {
                try {
                    for (int i = 0; i < NUM_CLIENTS; i++) {
                        try {
                            InetSocketAddress addr = new InetSocketAddress(
                                    "localhost", 10000 + (threadId * 1000) + i);

                            Socket socket = new Socket("localhost", SERVER_PORT);

                            clientManager.addClient(addr, new ClientConnection(socket, clientManager));
                            successCount.incrementAndGet();

                            if (i % 20 == 0) Thread.sleep(10);

                        } catch (Exception e) {
                            System.err.println("Error: " + e.getMessage());
                        }
                    }
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        latch.await(30, TimeUnit.SECONDS);
        serverRunning = false;

        int expected = NUM_CLIENTS * NUM_THREADS;
        int actual = clientManager.getClientCount();

        System.out.println("Expected: " + expected);
        System.out.println("Success count: " + successCount.get());
        System.out.println("Final count: " + actual);
    }
}