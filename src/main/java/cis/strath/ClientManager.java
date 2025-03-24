package cis.strath;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

import cis.strath.Common.ChannelEvent;
import cis.strath.Common.ChannelMessage;
import cis.strath.Common.Message;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IMessage;
import cis.strath.Packet.ChannelServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ClientManager implements IClientManager {
    // TODO: Take the this class out for an easy mark
    private final ConcurrentHashMap<InetSocketAddress, IClientConnection> clients = new ConcurrentHashMap<>();
    private final static Logger LOGGER = LogManager.getLogger(ClientManager.class);
    private final static ChannelServer channelServer = new ChannelServer();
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
    public void removeClient(InetSocketAddress clientAddress) {
        clients.remove(clientAddress);
        System.out.println("Client removed: " + clientAddress + ". Total clients: " + clients.size());
    }

    private void handleChannelMessage(ChannelMessage message, IClientConnection sender) {
        InetSocketAddress sockAddr;
        LOGGER.info("Received channel message from {}", message.getAddress());
        switch (message.getEvent()) {
            case CREATE:
                String chId = String.valueOf(Math.random() * 2000000);
                sockAddr = channelServer.addChannel(chId, message.getAddress());
                sender.sendMessage(new ChannelMessage(ChannelEvent.CREATE, chId, sockAddr));
                break;
            case JOIN: // TODO: update after changing handlers
                sockAddr = channelServer.addClientToChannel(message.getChannelId(), message.getAddress());
                if (sockAddr != null) {
                    sender.sendMessage(new ChannelMessage(ChannelEvent.JOIN, message.getChannelId(),message.getAddress()));
                } else {
                    sender.sendMessage(new ChannelMessage(ChannelEvent.FAILURE));
                }
                break;
            case LEAVE:
                sockAddr = channelServer.removeClientFromChannel(message.getChannelId(), message.getAddress());
                if (sockAddr != null) {
                    sender.sendMessage(new ChannelMessage(ChannelEvent.LEAVE, message.getChannelId(), message.getAddress()));
                } else {
                    sender.sendMessage(new ChannelMessage(ChannelEvent.FAILURE));
                }
                break;
        }

    }

    @Override
    public void broadcast(IMessage message, IClientConnection sender) throws InterruptedException {
        if (message instanceof Message) {
            // Do not add System messages
            chat.addMessage((Message) message);
        }
        if (message instanceof ChannelMessage) {
            handleChannelMessage((ChannelMessage) message, sender);
            return;
        }
        for (IClientConnection client : clients.values()) {
            if (client != sender) {
                client.sendMessage(message);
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
