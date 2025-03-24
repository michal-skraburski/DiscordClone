package cis.strath.Packet;

import java.io.IOException;
import java.net.*;
import java.util.concurrent.ConcurrentHashMap;

import cis.strath.Server;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.CapturePacket;

public class ChannelServer {
    private static final Logger LOGGER = LogManager.getLogger(ChannelServer.class);
    private DatagramSocket serverSock;
    private InetSocketAddress serverSockAddr;
    private final ConcurrentHashMap<String, RCManager> channelList;

    public ChannelServer() {
        channelList = new ConcurrentHashMap<>();
        InetAddress addr = (InetAddress) Server.getLocalAddress();;
        if (addr == null) {
            LOGGER.error("No local address found, no internet connection?");
            return;
        }
        RCManager.setChannelServer(this);
        // Port 0 should be able to get any available port.
        try {
            serverSock = new DatagramSocket(0, addr);
            serverSockAddr = (InetSocketAddress) serverSock.getLocalSocketAddress();
            LOGGER.info("ChannelServer listening on " + serverSockAddr.getAddress().getHostAddress() + ":" + serverSockAddr.getPort());
        } catch (SocketException e) {
            LOGGER.error("Error binding the address to socket", e);
            return;
        }
        this.run();
    }

    public InetSocketAddress gInetSocketAddress() {
        return serverSockAddr;
    }

    public void addChannel(String channelId, InetSocketAddress sockAddr) {
        RCManager rcManager = new RCManager(channelId);
        rcManager.addClient(sockAddr, new ResourceClient(channelId, sockAddr, rcManager));

        channelList.put(channelId, rcManager);

    }

    public void removeChannel(String channelId) {
        channelList.remove(channelId);
    }

    public void handlePacket(DatagramPacket packet) {
        byte[] data = packet.getData();
        CapturePacket unwrappedPacket = CapturePacket.unwrapPackage(data);

        assert unwrappedPacket != null;
        if (channelList.containsKey(unwrappedPacket.getTargetChannelId())) {
            RCManager rcMan = channelList.get(unwrappedPacket.getTargetChannelId());
            rcMan.broadcast(unwrappedPacket, packet.getSocketAddress());
        }
    }

    public void run() {
        new Thread(() -> {
            try {
                byte[] buffer = new byte[44500]; // WARN: arbitrary
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

                while (true) {
                    serverSock.receive(packet);
                    LOGGER.info("Received packet from " + packet.getSocketAddress());
                    // Process the received packet
                    handlePacket(packet);
                }
            } catch (IOException e) {
                LOGGER.error("Error in ChannelServer run method", e);
            }
        }).start();

    }

    public boolean removeClientFromChannel(String channelId, InetSocketAddress address) {

        if (channelList.containsKey(channelId)) {
            RCManager rcManager = channelList.get(channelId);
            // TODO: The user may not be in the client collection, add a better handler
            rcManager.removeClient(address);
            return true;
        } else {
            return false;
        }

    }

    public boolean addClientToChannel(String channelId, InetSocketAddress address) {
        if (channelList.containsKey(channelId)) {
            RCManager rcManager = channelList.get(channelId);
            // TODO: The user may already be in the client collection, add better handler
            rcManager.addClient(address, new ResourceClient(channelId, address, rcManager));
            return true;
        } else {
            return false;
        }
    }

}
