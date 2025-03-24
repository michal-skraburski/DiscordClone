package cis.strath;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

import cis.strath.Common.ChannelEvent;
import cis.strath.Common.ChannelMessage;
import cis.strath.Common.Message;
import cis.strath.Common.SystemMessage;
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
        channelServer.run();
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
        boolean bool;
        InetSocketAddress sockAddr = channelServer.gInetSocketAddress();
        String addr = sockAddr.getAddress().getHostAddress();
        LOGGER.info("Received channel message from {}:{}", message.getAddress(), message.getPort());
        int port = sockAddr.getPort();
        switch (message.getEvent()) {
            case CREATE:
                String chId = String.valueOf(Math.random() * 2000000);
                channelServer.addChannel(chId, new InetSocketAddress(message.getAddress(), message.getPort()));
                sender.sendMessage(new ChannelMessage(ChannelEvent.CREATE, chId, addr, port));
                break;
            case JOIN: // TODO: update after changing handlers
                bool = channelServer.addClientToChannel(message.getChannelId(),  new InetSocketAddress(message.getAddress(), message.getPort()));
                if (bool) {
                    sender.sendMessage(new ChannelMessage(ChannelEvent.JOIN, message.getChannelId(), addr, port));
                } else {
                    sender.sendMessage(new ChannelMessage(ChannelEvent.FAILURE));
                }
                break;
            case LEAVE:
                bool = channelServer.removeClientFromChannel(message.getChannelId(), new InetSocketAddress(message.getAddress(), message.getPort()));
                if (bool) {
                    sender.sendMessage(new ChannelMessage(ChannelEvent.LEAVE, message.getChannelId(), addr, port));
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
