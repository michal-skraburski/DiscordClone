package cis.strath.Packet;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Collection;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.CapturePacket;

public class RCManager {
    // TODO: Take the this class out for an easy mark
    private final ConcurrentHashMap<InetSocketAddress, ResourceClient> clients = new ConcurrentHashMap<>();
    private static ChannelServer channelServer;
    private final String channelId;
    private final static Logger LOGGER = LogManager.getLogger(RCManager.class);

    public RCManager(String channelId) {
        this.channelId = channelId;
        LOGGER.info("Created a channel with id ", channelId);
    }

    public static void setChannelServer(ChannelServer server) {
        channelServer = server;
    }

    public void addClient(InetSocketAddress clientAddress, ResourceClient client) {
        clients.put(clientAddress, client);
        LOGGER.info("Client added: " + clientAddress + ". Total clients: " + clients.size());
    }

    public void removeClient(InetSocketAddress clientAddress) {
        clients.remove(clientAddress);
        LOGGER.info("Client removed: " + clientAddress + ". Total clients: " + clients.size());

        if (clients.isEmpty()) {
            channelServer.removeChannel(channelId);
        }
    }

    public void broadcast(CapturePacket packet, SocketAddress sender) {
        LOGGER.info("Broadcasting packet " + packet.getPacket().length);
        if (!Objects.equals(packet.getTargetChannelId(), channelId)) {
            String f = String.format("Error packet arrived in case of wrong channel id, have %d, received %d",
                    channelId, packet.getTargetChannelId());
            LOGGER.error(f);
            return;
        }

        for (ResourceClient client : clients.values()) {
            if (client.getAddress() != sender) {
                client.sendMessage(packet);
            }
        }
    }

    public int getClientCount() {
        return clients.size();
    }

    public Collection<ResourceClient> getClients() {
        return clients.values();
    }

}
