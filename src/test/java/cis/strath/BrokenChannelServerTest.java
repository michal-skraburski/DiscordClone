package cis.strath;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.Description;
import org.junit.runners.model.Statement;

import cis.strath.Common.ChannelMessage;
import cis.strath.Interface.IClientConnection;
import cis.strath.Packet.ChannelState;
import cis.strath.Packet.ClientState;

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

        ClientConnection cc1 = new ClientConnection(null, null);
        cc1.setUDPAddress(new InetSocketAddress("localhost", 1234));
        instructions.add(Instruction.CREATE_CHANNEL);
        data.put(null, maintained_clients);

        ClientConnection cc2 = new ClientConnection(null, null);
        cc2.setUDPAddress(new InetSocketAddress("localhost", 12345));
        data.put(cc1, null);
        instructions.add(Instruction.ADD_CLIENT_TO_CHANNEL);

        instructions.add(Instruction.ADD_CLIENT_TO_CHANNEL);
        data.put(cc1, null);
    }

    @BrokenTest
    @Test
    public void runConcurrentTest() {
        BrokenChannelServer server = new BrokenChannelServer();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicInteger index = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(2);
        LinkedHashMap<Object, Object> data = new LinkedHashMap<>();
        LinkedList<Instruction> instructions = new LinkedList<>();

        populateInstructions(data, instructions);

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

        public void sendBroadcast(ChannelState channelId, ChannelMessage message) {

            channelList.get(channelId).forEach(client -> {
                try {
                    client.sendMessage(message);
                } catch (IOException e) {
                    // LOGGER.error("Failed to send message to client", e);
                }
            });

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
