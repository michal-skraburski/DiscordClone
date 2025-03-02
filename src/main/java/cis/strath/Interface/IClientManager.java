package cis.strath.Interface;

import java.net.InetSocketAddress;
import java.util.Collection;

public interface IClientManager {
    void addClient(InetSocketAddress clientAddress, IClientConnection connection);

    void removeClient(InetSocketAddress clientAddress);

    void broadcast(ICompiledMessage message, IClientConnection sender) throws InterruptedException;

    int getClientCount();

    Collection<IClientConnection> getClients();
}
