package cis.strath;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import cis.strath.Common.Message;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;

public class ClientManager implements IClientManager {
    private final ConcurrentHashMap<InetSocketAddress, IClientConnection> clients = new ConcurrentHashMap<>();
    private final IChat chat;

    public ClientManager(IChat chat) {
        this.chat = chat;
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
    public void broadcast(Message message, IClientConnection sender) throws InterruptedException {
        chat.addMessage(message);
        for (IClientConnection client : clients.values()) {
            if (client != sender) {
                client.sendMessage(new Message(message.username(), message.content()));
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
