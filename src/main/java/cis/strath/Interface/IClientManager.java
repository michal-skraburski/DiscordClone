package cis.strath.Interface;

import java.net.InetSocketAddress;
import java.util.Collection;

public interface IClientManager {
    void addClient(InetSocketAddress clientAddress, IClientConnection connection);

    IChat getChat();

    void removeClient(InetSocketAddress clientAddress, IClientConnection connection);

    void broadcast(IMessage message, IClientConnection sender) throws InterruptedException;

    int getClientCount();

    Collection<IClientConnection> getClients();
}
