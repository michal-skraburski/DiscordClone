package cis.strath.Packet;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.concurrent.ConcurrentHashMap;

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
        InetAddress addr;
        RCManager.setChannelServer(this);
        try {
            addr = InetAddress.getLocalHost();
        } catch (UnknownHostException e) {
            LOGGER.error("Error getting the LocalHost ip", e);
            return;
        }
        // Port 0 should be able to get any available port.
        serverSockAddr = new InetSocketAddress(addr, 0);
        try {
            serverSock = new DatagramSocket(serverSockAddr);
        } catch (SocketException e) {
            LOGGER.error("Error binding the address to socket", e);
            return;
        }
    }

    public InetSocketAddress gInetSocketAddress() {
        return serverSockAddr;
    }

    public void addChannel(String channelId, InetSocketAddress sockAddr) {
        RCManager rcManager = new RCManager(channelId);
        rcManager.addClient(sockAddr, new ResourceClient(channelId, sockAddr));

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
                byte[] buffer = new byte[44100*16];
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

                while (true) {
                    serverSock.receive(packet);
                    // Process the received packet
                    handlePacket(packet);
                }
            } catch (IOException e) {
                LOGGER.error("Error in ChannelServer run method", e);
            }
        });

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
            rcManager.addClient(address, new ResourceClient(channelId, address));
            return true;
        } else {
            return false;
        }
    }

}
