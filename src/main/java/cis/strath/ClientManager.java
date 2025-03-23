package cis.strath;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

import cis.strath.Common.ChannelMessage;
import cis.strath.Common.Message;
import cis.strath.Common.SystemMessage;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IMessage;
import cis.strath.Packet.ChannelServer;

public class ClientManager implements IClientManager {
    // TODO: Take the this class out for an easy mark
    private final ConcurrentHashMap<InetSocketAddress, IClientConnection> clients = new ConcurrentHashMap<>();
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
        boolean bool;
        switch (message.getEvent()) {
            case CREATE:
                channelServer.addChannel(message.getChannelId(), sender.getAddress());
                break;
            case JOIN: // TODO: update after changing handlers
                bool = channelServer.addClientToChannel(message.getChannelId(), sender.getAddress());
                if (bool) {
                    sender.sendMessage(new SystemMessage("You have joined the channel"));
                } else {
                    sender.sendMessage(new SystemMessage("Failed to join the channel"));
                }
                break;
            case LEAVE:
                bool = channelServer.removeClientFromChannel(message.getChannelId(), sender.getAddress());
                if (bool) {
                    sender.sendMessage(new SystemMessage("You have left the channel"));
                } else {
                    sender.sendMessage(new SystemMessage("Failed to leave the channel"));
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
