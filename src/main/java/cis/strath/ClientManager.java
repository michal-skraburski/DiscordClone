package cis.strath;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import cis.strath.Common.Message;
import cis.strath.Common.SystemMessage;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IMessage;

public class ClientManager implements IClientManager {
    // TODO: Take the this class out for an easy mark
    private final ConcurrentHashMap<InetSocketAddress, IClientConnection> clients = new ConcurrentHashMap<>();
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

    @Override
    public void broadcast(IMessage message, IClientConnection sender) throws InterruptedException {
        if (!(message instanceof SystemMessage)) {
            // Do not add System messages
            chat.addMessage(message);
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
