package cis.strath;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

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
    public void broadcast(String content, IClientConnection sender) throws InterruptedException {
        chat.addMessage(sender.getUsername(), content);
        for (IClientConnection client : clients.values()) {
            if (client != sender) {
                client.sendMessage(new Message(sender.getUsername(), sender.getUsername() + ": " + content));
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
