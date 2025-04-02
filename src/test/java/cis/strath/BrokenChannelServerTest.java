package cis.strath;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.annotation.Annotation;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.Description;
import org.junit.runners.model.Statement;

import cis.strath.Common.*;
import cis.strath.Interface.*;
import cis.strath.Interface.IClientManager;
import cis.strath.Common.ChannelMessage;
import cis.strath.Interface.IClientConnection;
import cis.strath.Packet.ChannelState;
import cis.strath.Packet.ClientState;
import cis.strath.Packet.ChannelServer;

public class BrokenChannelServerTest {
    private static final Logger TEST_LOGGER = LogManager.getLogger(BrokenChannelServerTest.class);

    public @interface BrokenTest {
        // Marker
    }

    public class ExpectedFailure implements TestRule {
        @Override
        public Statement apply(Statement base, Description description) {
            return statement(base, description);
        }

        private Statement statement(final Statement base, final Description description) {
            return new Statement() {
                @Override
                public void evaluate() throws Throwable {
                    try {
                        base.evaluate();
                    } catch (Throwable e) {
                        if (description.getAnnotation(BrokenTest.class) != null) {
                            // you can do whatever you like here.
                            TEST_LOGGER.warn("Test failed as expected");
                        } else {
                            throw e;
                        }
                    }
                }
            };
        }

    }

    public enum Instruction {
        CREATE_CHANNEL, ADD_CHANNEL, REMOVE_CHANNEL, REMOVE_CLIENT_FROM_ANY_CHANNEL, GET_CHANNEL_TYPE,
        REMOVE_CLIENT_FROM_CHANNEL, SEND_BROADCAST, ADD_CLIENT_TO_CHANNEL, GET_CLIENTS
    }

    public void populateInstructions(HashMap<Object, Object> data, LinkedList<Instruction> instructions) {
        ArrayList<IClientConnection> maintained_clients = new ArrayList<>();
        ChannelState channel = new ChannelState("channel", ChannelMessage.Type.VIDEO);

        // Create multiple test clients with different ports
        ClientConnection cc1;
        ClientConnection cc2;
        ClientConnection cc3;
        ClientConnection cc4;
        try {
            cc1 = new ClientConnection(new Socket(), null);
            cc1.setUDPAddress(new InetSocketAddress("localhost", 1234));
            cc2 = new ClientConnection(new Socket(), null);
            cc2.setUDPAddress(new InetSocketAddress("localhost", 12345));
            cc3 = new ClientConnection(new Socket(), null);
            cc3.setUDPAddress(new InetSocketAddress("localhost", 12346));
            cc4 = new ClientConnection(new Socket(), null);
            cc4.setUDPAddress(new InetSocketAddress("localhost", 12347));
            // Original test sequence (unchanged)
            instructions.add(Instruction.CREATE_CHANNEL);
            data.put(null, maintained_clients.clone());

            maintained_clients.add(cc1);
            data.put(cc1, maintained_clients.clone());
            instructions.add(Instruction.ADD_CLIENT_TO_CHANNEL);

            maintained_clients.add(cc2);
            data.put(cc2, maintained_clients.clone());
            instructions.add(Instruction.ADD_CLIENT_TO_CHANNEL);

            // Expanded test sequence
            // Test removing client cc1
            maintained_clients.remove(cc1);
            data.put(cc1, maintained_clients.clone());
            instructions.add(Instruction.REMOVE_CLIENT_FROM_CHANNEL);

            // Test adding client cc3
            maintained_clients.add(cc3);
            data.put(cc3, maintained_clients.clone());
            instructions.add(Instruction.ADD_CLIENT_TO_CHANNEL);

            // Test broadcast operation
            ChannelMessage testMessage = new ChannelMessage(ChannelMessage.Event.JOIN,
                    ChannelMessage.Type.VIDEO,
                    channel.channelId());
            data.put(testMessage, maintained_clients.size());
            instructions.add(Instruction.SEND_BROADCAST);

            // // Test removing client from any channel (cc2)
            maintained_clients.remove(cc2);
            data.put(cc2, maintained_clients.clone());
            instructions.add(Instruction.REMOVE_CLIENT_FROM_ANY_CHANNEL);

            // Test adding client cc4
            maintained_clients.add(cc4);
            data.put(cc4, maintained_clients.clone());
            instructions.add(Instruction.ADD_CLIENT_TO_CHANNEL);

            // Test get channel type
            data.put(channel.channelId(), ChannelMessage.Type.VIDEO);
            instructions.add(Instruction.GET_CHANNEL_TYPE);

            // Test get clients list
            data.put(channel.channelId(), new ArrayList<>(maintained_clients));
            instructions.add(Instruction.GET_CLIENTS);

            // Test channel removal
            data.put(channel.channelId(), true);
            instructions.add(Instruction.REMOVE_CHANNEL);

            // Test recreating channel
            data.put(null, new ArrayList<>());
            instructions.add(Instruction.CREATE_CHANNEL);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

    }

    public class ClientConnection implements IClientConnection {
        private static final Logger LOGGER = LogManager.getLogger(ClientConnection.class);
        private final Socket socket;
        private final IClientManager clientManager;
        private Identity identity;
        private InetSocketAddress udpAddress;

        public ClientConnection(Socket socket, IClientManager clientManager) throws IOException {
            this.socket = socket;
            this.clientManager = clientManager;

        }

        public ClientState getClientState() {
            return new ClientState(identity, udpAddress);
        }

        @Override
        public void sendMessage(IMessage message) {

        }

        @Override
        public void run() {

        }

        public void disconnect() {

            try {
                socket.close();
            } catch (IOException e) {
                LOGGER.trace(e);
            }
        }

        public void setUDPAddress(InetSocketAddress udpAddress) {
            this.udpAddress = udpAddress;
        }

        public InetSocketAddress getUDPAddress() {
            return udpAddress;
        }

        @Override
        public void sendMessage(Object message) {
            throw new UnsupportedOperationException("Not implemented");
        }

        @Override
        public Identity getIdentity() {
            return this.identity;
        }

        public static Logger getLogger() {
            return LOGGER;
        }

        public Socket getSocket() {
            return socket;
        }

        public IClientManager getClientManager() {
            return clientManager;
        }

        public InetSocketAddress getUdpAddress() {
            return udpAddress;
        }

        @Override
        public InetSocketAddress getAddress() {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'getAddress'");
        }

    }

    @Test
    public void runGoodConcurrentTest() throws InterruptedException {
        ChannelServer server = new ChannelServer();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicInteger index = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(2);
        LinkedHashMap<Object, Object> data = new LinkedHashMap<>();
        LinkedList<Instruction> instructions = new LinkedList<>();
        AtomicReference<Throwable> error = new AtomicReference<>();

        // Populate test instructions and expected outcomes
        populateInstructions(data, instructions);
        List<Object> expectedOutputs = new ArrayList<>(data.values());

        // Create worker tasks
        Runnable worker = () -> {
            try {
                while (true) {
                    int currentIndex = index.getAndIncrement();
                    if (currentIndex >= instructions.size()) {
                        break;
                    }

                    Instruction instruction = instructions.get(currentIndex);
                    Object input = data.keySet().toArray()[currentIndex];
                    Object expectedOutput = expectedOutputs.get(currentIndex);

                    switch (instruction) {
                        case CREATE_CHANNEL:
                            server.createChannel(new ChannelState("channel", ChannelMessage.Type.VIDEO));
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case ADD_CLIENT_TO_CHANNEL:
                            IClientConnection client = (IClientConnection) input;
                            server.addClientToChannel("channel", client);
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case REMOVE_CLIENT_FROM_CHANNEL:
                            IClientConnection clientToRemove = (IClientConnection) input;
                            server.removeClientFromChannel("channel", clientToRemove);
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case REMOVE_CLIENT_FROM_ANY_CHANNEL:
                            IClientConnection clientToRemoveAny = (IClientConnection) input;
                            server.removeClientFromAnyChannel(clientToRemoveAny);
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

//                        case SEND_BROADCAST:
//                            ChannelMessage message = (ChannelMessage) input;
//                            int expectedRecipients = (int) expectedOutput;
//                            // In a real test, you'd mock clients and verify they received messages
//                            server.sendBroadcast(new ChannelState("channel", ChannelMessage.Type.VIDEO), message);
//                            assertEquals(expectedRecipients, server.getClients("channel").size());
//                            break;

                        case GET_CHANNEL_TYPE:
                            assertEquals(expectedOutput, server.getChannelType("channel"));
                            break;

                        case GET_CLIENTS:
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case REMOVE_CHANNEL:
                            assertTrue(server.removeChannel("channel"));
                            break;
                    }

                    // Add small random delay to increase chance of catching concurrency issues
                    if (ThreadLocalRandom.current().nextInt(10) == 0) {
                        Thread.sleep(1);
                    }
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            } finally {
                latch.countDown();
            }
        };

        // Execute both workers
        executor.execute(worker);
        executor.execute(worker);

        // Wait for completion
        latch.await();
        executor.shutdown();

        // Verify no errors occurred
        if (error.get() != null) {
            TEST_LOGGER.error("Test failed in one of the threads {}", error);
            throw new AssertionError("Test failed in one of the threads", error.get());
        }

        // Final state verification
        assertFalse("Channel should be removed", server.removeChannel("channel"));
        assertEquals("All operations should complete",
                instructions.size(), index.get());

    }

    @BrokenTest
    @Test
    public void runConcurrentTest() throws InterruptedException {
        BrokenChannelServer server = new BrokenChannelServer();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicInteger index = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(2);
        LinkedHashMap<Object, Object> data = new LinkedHashMap<>();
        LinkedList<Instruction> instructions = new LinkedList<>();
        AtomicReference<Throwable> error = new AtomicReference<>();

        // Populate test instructions and expected outcomes
        populateInstructions(data, instructions);
        List<Object> expectedOutputs = new ArrayList<>(data.values());

        // Create worker tasks
        Runnable worker = () -> {
            try {
                while (true) {
                    int currentIndex = index.getAndIncrement();
                    if (currentIndex >= instructions.size()) {
                        break;
                    }

                    Instruction instruction = instructions.get(currentIndex);
                    Object input = data.keySet().toArray()[currentIndex];
                    Object expectedOutput = expectedOutputs.get(currentIndex);

                    switch (instruction) {
                        case CREATE_CHANNEL:
                            server.createChannel(new ChannelState("channel", ChannelMessage.Type.VIDEO));
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case ADD_CLIENT_TO_CHANNEL:
                            IClientConnection client = (IClientConnection) input;
                            server.addClientToChannel("channel", client);
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case REMOVE_CLIENT_FROM_CHANNEL:
                            IClientConnection clientToRemove = (IClientConnection) input;
                            server.removeClientFromChannel("channel", clientToRemove);
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case REMOVE_CLIENT_FROM_ANY_CHANNEL:
                            IClientConnection clientToRemoveAny = (IClientConnection) input;
                            server.removeClientFromAnyChannel(clientToRemoveAny);
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case SEND_BROADCAST:
                            ChannelMessage message = (ChannelMessage) input;
                            int expectedRecipients = (int) expectedOutput;
                            // In a real test, you'd mock clients and verify they received messages
                            server.sendBroadcast(new ChannelState("channel", ChannelMessage.Type.VIDEO), message);
                            assertEquals(expectedRecipients, server.getClients("channel").size());
                            break;

                        case GET_CHANNEL_TYPE:
                            assertEquals(expectedOutput, server.getChannelType("channel"));
                            break;

                        case GET_CLIENTS:
                            assertEquals(expectedOutput, server.getClients("channel"));
                            break;

                        case REMOVE_CHANNEL:
                            assertTrue(server.removeChannel("channel"));
                            break;
                    }

                    // Add small random delay to increase chance of catching concurrency issues
                    if (ThreadLocalRandom.current().nextInt(10) == 0) {
                        Thread.sleep(1);
                    }
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            } finally {
                latch.countDown();
            }
        };

        // Execute both workers
        executor.execute(worker);
        executor.execute(worker);

        // Wait for completion
        latch.await();
        executor.shutdown();

        // Verify no errors occurred
        if (error.get() != null) {

            TEST_LOGGER.error("Test failed in one of the threads {}", error);
            throw new AssertionError("Test failed in one of the threads", error.get());
        }

        // Final state verification
        assertFalse("Channel should be removed", server.removeChannel("channel"));
        assertEquals("All operations should complete",
                instructions.size(), index.get());

    }

    private class BrokenChannelServer {
        private static final Logger LOGGER = LogManager.getLogger(BrokenChannelServer.class);
        private final HashMap<ChannelState, ArrayList<IClientConnection>> channelList;

        public BrokenChannelServer() {
            channelList = new HashMap<>();
        }

        public void createChannel(ChannelState channelId) {
            channelList.put(channelId, new ArrayList<IClientConnection>());
        }

        public void addChannel(ChannelState channelId, IClientConnection client) {
            ArrayList<IClientConnection> clients = new ArrayList<IClientConnection>();
            clients.add(client);
            channelList.put(channelId, clients);
            return;
        }

        public boolean removeChannel(String channelId) {
            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    channelList.remove(entry.getKey());
                    return true;
                }
            }

            return false;
        }

        public void removeClientFromAnyChannel(IClientConnection client) {

            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                List<IClientConnection> clients = entry.getValue();
                if (clients.contains(client)) {
                    clients.remove(client);
                }
            }

        }

        public ChannelMessage.Type getChannelType(String channelId) {

            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    return entry.getKey().type();
                }
            }

            return null;
        }

        public boolean removeClientFromChannel(String channelId, IClientConnection client) {

            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    entry.getValue().remove(client);
                    return true;
                }
            }

            return false;

        }

        public int sendBroadcast(ChannelState channelId, ChannelMessage message) {

            channelList.get(channelId).forEach(client -> {
                try {
                    client.sendMessage(message);
                } catch (IOException e) {
                    // LOGGER.error("Failed to send message to client", e);
                }
            });

            return channelList.get(channelId).size();

        }

        public boolean addClientToChannel(String channelId, IClientConnection client) {

            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    entry.getValue().add(client);
                    return true;
                }
            }
            return false;

        }

        public List<ClientState> getClients(String chId) {
            List<ClientState> clients;

            ChannelState chState = channelList.keySet().stream().filter(ch -> ch.channelId().equals(chId))
                    .findFirst()
                    .orElse(null);
            clients = channelList.get(chState).stream().map(client -> ((ClientConnection) client).getClientState())
                    .toList();

            return clients;
        }

    }
}
