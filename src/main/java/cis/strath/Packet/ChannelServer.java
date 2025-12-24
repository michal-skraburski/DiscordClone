package cis.strath.Packet;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import cis.strath.ClientConnection;
import cis.strath.Common.ChannelMessage;
import cis.strath.Interface.IClientConnection;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ChannelServer {
    private static final Logger LOGGER = LogManager.getLogger(ChannelServer.class);
    private final HashMap<ChannelState, ArrayList<IClientConnection>> channelList;
    private ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public ChannelServer() {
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
        try {
            lock.writeLock().lock();
            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    channelList.remove(entry.getKey());
                    return true;
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
        return false;
    }

    public void removeClientFromAnyChannel(IClientConnection client) {
        try {
            lock.writeLock().lock();
            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                List<IClientConnection> clients = entry.getValue();
                if (clients.contains(client)) {
                    clients.remove(client);
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public ChannelMessage.Type getChannelType(String channelId) {
        try {
            lock.readLock().lock();
            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    return entry.getKey().type();
                }
            }
        } finally {
            lock.readLock().unlock();
        }
        return null;
    }

    public boolean removeClientFromChannel(String channelId, IClientConnection client) {
        try {
            lock.writeLock().lock();
            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    entry.getValue().remove(client);
                    return true;
                }
            }
            lock.writeLock().unlock();
        } catch (Exception e) {
            LOGGER.error("Failed to remove client from channel", e);
        }

        return false;

    }

    public void sendBroadcast(String channelId, ChannelMessage message) {
        try {
            lock.readLock().lock();
            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    entry.getValue().forEach(client -> {
                        try {
                            client.sendMessage(message);
                        } catch (IOException e) {
                            LOGGER.error("Failed to send message to client", e);
                        }
                    });
                }
            }
        } finally

        {
            lock.readLock().unlock();
        }
    }

    public boolean addClientToChannel(String channelId, IClientConnection client) {
        try {
            lock.readLock().lock();
            for (Entry<ChannelState, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
                if (entry.getKey().channelId().equals(channelId)) {
                    entry.getValue().add(client);
                    return true;
                }
            }
            return false;
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<ClientState> getClients(String chId) {
        List<ClientState> clients;
        try {
            lock.readLock().lock();
            ChannelState chState = channelList.keySet().stream().filter(ch -> ch.channelId().equals(chId)).findFirst()
                    .orElse(null);
            clients = channelList.get(chState).stream().map(client -> ((ClientConnection) client).getClientState())
                    .toList();
        } finally {
            lock.readLock().unlock();
        }
        return clients;
    }

}
