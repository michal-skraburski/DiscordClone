package cis.strath;

import cis.strath.Common.Message;
import cis.strath.Interface.IChat;

import cis.strath.Interface.IMessage;
import org.junit.Test;

import cis.strath.Common.Identity;

// test file for to demo "chat" and "broken chat" classes. showing why "chat" would be bad without thread safety

public class BrokenChatTest {
    private static final int numOfThreads = 100;
    private static final int messagePerThread = 10;
    private static int messageCounter = 0;
    private static final Object lock = new Object();

    @Test
    public void BadChatTest() {
        IChat chat = new BrokenChat(); // test the brokenChat class
        //IChat chat = new Chat(); // test the Chat class

        // store writer and reader threads in an array
        Thread[] writers = new Thread[numOfThreads];
        Thread[] readers = new Thread[numOfThreads];
        // switch to stop reader threads
        final boolean[] running = { true };

        // make writer and reader threads
        for (int i = 0; i < numOfThreads; i++) {
            final int threadId = i;

            // writer thread
            writers[i] = new Thread(() -> {
                try {
                    // give each thread a unique name
                    Identity identity = new Identity("Thread-" + threadId);
                    // send messages
                    for (int j = 0; j < messagePerThread; j++) {
                        chat.addMessage(new Message(identity, "Message " + j));
                    }
                } catch (Exception e) {
                    System.err.println("Writer " + threadId + " failed: " + e.getMessage());
                }
            });

            // reader thread
            readers[i] = new Thread(() -> {
                try {
                    // read while switch is true
                    while (running[0]) {
                        IMessage message = chat.getMessage();
                        if (message != null) {
                            synchronized (lock) {
                                messageCounter++;
                            }
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Reader " + threadId + " failed: " + e.getMessage());
                }
            });
        }

        for (Thread thread : writers)
            thread.start();
        for (Thread thread : readers)
            thread.start();

        try {
            for (Thread t : writers)
                t.join();
            Thread.sleep(1000);
            running[0] = false;

            // calculate results
            int total = numOfThreads * messagePerThread;
            int messagesProcessed = messageCounter;
            int messagesInQueue = chat.getMessageCount();
            int messagesLost = total - (messagesProcessed + messagesInQueue);

            // print results
            System.out.println("total messages: " + total);
            System.out.println("messages processed: " + messagesProcessed);
            System.out.println("messages left in queue: " + messagesInQueue);
            System.out.println("messages lost: " + messagesLost);

        } catch (InterruptedException e) {
        }
    }
    @Test
    public void test() throws InterruptedException {
        IChat chat = new Chat();
        Message msg = new Message(null, "Hello");
        chat.addMessage(msg);
        System.out.println(chat.getMessage());
    }
}
