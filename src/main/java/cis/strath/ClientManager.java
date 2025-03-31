package cis.strath;

import java.awt.Color;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Collection;
import cis.strath.Common.ChannelMessage;
import cis.strath.Common.ChannelMessage.Event;
import cis.strath.Common.Identity;

import java.util.List;
import cis.strath.Common.WhiteboardMessage;
import cis.strath.Common.WhiteboardState;
import cis.strath.Common.Message;
import cis.strath.Common.SystemMessage;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IMessage;
import cis.strath.Packet.ChannelServer;
import cis.strath.Packet.ChannelState;
import cis.strath.Packet.ClientState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ClientManager implements IClientManager {
    private final static Logger LOGGER = LogManager.getLogger(ClientManager.class);
    private final static ChannelServer channelServer = new ChannelServer();
    private final OurConcurrentHashMap<InetSocketAddress, IClientConnection> clients = new OurConcurrentHashMap<>();
    private final WhiteboardState whiteboard = new WhiteboardState();
    private final IChat chat;

    public ClientManager(IChat chat) {
        this.chat = chat;
    }

    public IChat getChat() {
        return chat;
    }

    @Override
    public void addClient(InetSocketAddress clientAddress, IClientConnection client) {
        clients.put(clientAddress, client);
        System.out.println("Client added: " + clientAddress + ". Total clients: " + clients.size());
    }

    @Override
    public void removeClient(InetSocketAddress clientAddress, IClientConnection client) {
        clients.remove(clientAddress);
        channelServer.removeClientFromAnyChannel(client);
        try {
            broadcast(
                    new SystemMessage(
                            "User left: " + client.getIdentity().username()),
                    null);
        } catch (InterruptedException e) {
            LOGGER.error("Error broadcasting user left message", e);
        }
        System.out.println("Client removed: " + clientAddress + ". Total clients: " + clients.size());
    }

    private void handleChannelMessage(ChannelMessage message, IClientConnection sender) {
        boolean success;
        LOGGER.info("Received channel message from {}", sender.getAddress());
        if (message.getState() != null) {

            ClientState state = message.getState();
            if (state.getIdentity() == null) {
                LOGGER.error("Identity cannot be null");
                throw new RuntimeException("Identity cannot be null");
            }
            if (state.getUdpAddress() != null) {
                ((ClientConnection) sender).setUDPAddress(message.getState().getUdpAddress());
                // WARN: Assuming Identity is correct. This could cause desync.
                // ((ClientConnection) sender).setIdentity(message.getState().getIdentity());
            } else {
                LOGGER.warn("No UDP address passed in ChannelMessage");
            }
            // LOGGER.info("Setting client state, {} & {}", state.getIdentity(),
            // state.getUdpAddress());
        } else {
            LOGGER.warn("No state passed in ChannelMessage");
        }

        ChannelMessage.Type type = message.getType(); // WARN: Cannot be null
        if (type == null) {
            LOGGER.error("ChannelMessage type cannot be null");
            throw new RuntimeException("ChannelMessage type cannot be null");
        }

        try {
            switch (message.getEvent()) {
                case CREATE:
                    String chId = String.valueOf((int) Math.floor(Math.random() * 200000));
                    channelServer.createChannel(new ChannelState(chId, type));
                    broadcast(new ChannelMessage(Event.CREATE, type, chId), null);
                    break;
                case JOIN:
                    chId = message.getChannelId();
                    ChannelMessage.Type chType = channelServer.getChannelType(chId);
                    if (type != channelServer.getChannelType(chId)) {
                        LOGGER.error("Incorrect channel type passed, recieved {}, got {}", type, chType);
                        sender.sendMessage(new ChannelMessage(Event.FAILURE, chType));
                        return;
                    }
                    success = channelServer.addClientToChannel(chId, sender);
                    if (success) {
                        sender.sendMessage(
                                new ChannelMessage(Event.JOIN, type, chId, channelServer.getClients(chId)));
                        broadcast(
                                new ChannelMessage(Event.JOIN, type, chId,
                                        ((ClientConnection) sender).getClientState()),
                                null);
                    } else {
                        sender.sendMessage(new ChannelMessage(Event.FAILURE, type));
                    }
                    break;
                case LEAVE:
                    chId = message.getChannelId();
                    success = channelServer.removeClientFromChannel(chId, sender);
                    chType = channelServer.getChannelType(chId);
                    if (type != channelServer.getChannelType(chId)) {
                        LOGGER.error("Incorrect channel type passed, recieved {}, got {}", type, chType);
                        sender.sendMessage(new ChannelMessage(Event.FAILURE, chType));
                        return;
                    }
                    if (success) {
                        sender.sendMessage(
                                new ChannelMessage(Event.LEAVE, type, chId));
                        broadcast(
                                new ChannelMessage(Event.LEAVE, type, chId,
                                        ((ClientConnection) sender).getClientState()),
                                null);

                    } else {
                        sender.sendMessage(new ChannelMessage(Event.FAILURE, type));
                    }
                    break;
            }
        } catch (IOException e) {
            LOGGER.error("Error handling channel message", e);
        } catch (InterruptedException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

    }

    private void handleWhiteboardMessage(WhiteboardMessage message) {
        LOGGER.info("Received whiteboard message from {}", message.getIdentity());
        switch (message.getType()) {
            case DRAW_PIXEL:
                whiteboard.drawPixel(message.getX1(), message.getY1(), message.getColor());
                break;
            case DRAW_LINE:
                whiteboard.drawLine(message.getX1(), message.getY1(), message.getX2(), message.getY2(),
                        message.getColor());
                break;
            case CLEAR:
                whiteboard.clear();
                break;
            case REQUEST_STATE:
                if (message.getState() != null) {
                    Color[][] state = message.getState();
                    for (int x = 0; x < whiteboard.getWidth(); x++) {
                        for (int y = 0; y < whiteboard.getHeight(); y++) {
                            whiteboard.drawPixel(x, y, state[x][y]);
                        }
                    }
                }
                Color[][] state = new Color[whiteboard.getWidth()][whiteboard.getHeight()];
                for (int x = 0; x < whiteboard.getWidth(); x++) {
                    for (int y = 0; y < whiteboard.getHeight(); y++) {
                        state[x][y] = whiteboard.getPixel(x, y);
                    }
                }
                sendMessageToClient(
                        new WhiteboardMessage(WhiteboardMessage.Type.REQUEST_STATE, state,
                                new Identity("System")),
                        message.getIdentity());
                break;
        }
    }

    public void sendMessageToClient(IMessage message, Identity identity) {
        List<IClientConnection> clientsCopy = new ArrayList<>(clients.values());

        for (IClientConnection client : clientsCopy) {
            if (client.getIdentity().equals(identity)) {
                try {
                    client.sendMessage(message);
                } catch (IOException e) {
                    System.out.println("Failed to send to client, removing: " + client.getAddress());
                    removeClient(client.getAddress(), client);
                }
            }
        }

    }

    @Override
    public void broadcast(IMessage message, IClientConnection sender) throws InterruptedException {
        if (!(message instanceof SystemMessage)) {
            // Do not add System messages
            chat.addMessage(message);
        }
        if (message instanceof ChannelMessage) {
            if (sender != null) {
                handleChannelMessage((ChannelMessage) message, sender);
                return;
            } // else just broadcast
        }
        if (message instanceof WhiteboardMessage) {
            handleWhiteboardMessage((WhiteboardMessage) message);
            // Do not return, broadcast the message to all clients
        }

        // Copy on Write/Read?
        List<IClientConnection> clientsCopy = new ArrayList<>(clients.values());
        LOGGER.info("Broadcasting message to {} clients", clientsCopy.size());
        for (IClientConnection client : clientsCopy) {
            LOGGER.info("Sending message to client: {}", client.getAddress());
            try {
                client.sendMessage(message);
            } catch (IOException e) {
                System.out.println("Failed to send to client, removing: " + client.getAddress());
                removeClient(client.getAddress(), client);
            }
        }
    }

    @Override
    public int getClientCount() {
        return clients.size();
    }

    @Override
    public Collection<IClientConnection> getClients() {
        return clients.values();
    }
}
