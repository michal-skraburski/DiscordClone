package cis.strath.Packet;

import java.io.IOException;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

import cis.strath.ClientConnection;
import cis.strath.Common.ChannelMessage;
import cis.strath.Interface.IClientConnection;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ChannelServer {
    private static final Logger LOGGER = LogManager.getLogger(ChannelServer.class);
    private final ConcurrentHashMap<String, ArrayList<IClientConnection>> channelList;

    public ChannelServer() {
        channelList = new ConcurrentHashMap<>();
    }

    public void createChannel(String channelId) {
        channelList.put(channelId, new ArrayList<IClientConnection>());
    }

    public void addChannel(String channelId, IClientConnection client) {
        ArrayList<IClientConnection> clients = new ArrayList<IClientConnection>();
        clients.add(client);
        channelList.put(channelId, clients);
        return;
    }

    public boolean removeChannel(String channelId) {
        if (channelId.contains(channelId)) {
            channelList.remove(channelId);
            return true;
        }

        return false;
    }

    public void removeClientFromAnyChannel(IClientConnection client) {
        for (Entry<String, ArrayList<IClientConnection>> entry : channelList.entrySet()) {
            List<IClientConnection> clients = entry.getValue();
            if (clients.contains(client)) {
                clients.remove(client);
            }
        }
    }

    public boolean removeClientFromChannel(String channelId, IClientConnection client) {

        if (channelList.containsKey(channelId)) {
            // TODO: The user may not be in the client collection, add a better handler
            channelList.get(channelId).remove(client);
            return true;
        } else {
            return false;
        }

    }

    public void sendBroadcast(String channelId, ChannelMessage message) {
        channelList.get(channelId).forEach(client -> {
            try {
                client.sendMessage(message);
            } catch (IOException e) {
                LOGGER.error("Failed to send message to client", e);
            }
        });
    }

    public boolean addClientToChannel(String channelId, IClientConnection client) {
        if (channelList.containsKey(channelId)) {
            channelList.get(channelId).add(client);
            // TODO: The user may already be in the client collection, add better handler
            return true;
        } else {
            return false;
        }
    }

    public List<ClientState> getClients(String chId) {
        return channelList.get(chId).stream().map(client -> ((ClientConnection) client).getClientState()).toList();
    }

}
