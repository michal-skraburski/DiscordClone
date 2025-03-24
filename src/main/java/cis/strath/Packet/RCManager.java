package cis.strath.Packet;

import java.io.*;
import java.net.*;
import java.util.Collection;
import java.util.concurrent.*;

import cis.strath.Server;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class RCManager implements Runnable {
    // TODO: Take the this class out for an easy mark
    private final CopyOnWriteArrayList<ResourceClient> clients = new CopyOnWriteArrayList<>();
    private final ExecutorService packetProcessor = Executors.newCachedThreadPool();
    private final BlockingQueue<byte[]> packetQueue = new LinkedBlockingQueue<>();
    private static ChannelServer channelServer;
    private DatagramSocket sock;
    private final String channelId;
    private final static Logger LOGGER = LogManager.getLogger(RCManager.class);

    public RCManager(String channelId) {
        this.channelId = channelId;
        try {

            this.sock = new DatagramSocket(0, Server.getLocalAddress());
            this.sock.setReuseAddress(true);
            //this.sock.setReceiveBufferSize(32768);
            LOGGER.info("RCManager created, listening to {}", sock.getLocalSocketAddress());
        } catch (SocketException e) {
            LOGGER.error("Error trying to create a client", e);
        }
        new Thread(()-> {
            while (true)   {
                try {
                    byte[] packet = packetQueue.take();
                    broadcast(packet);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }).start();
        LOGGER.info("Created a channel with id " + channelId);
    }

    @Override
    public void run() {
        byte[] buf = new byte[32];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        while (!sock.isClosed()) {
            try {
                LOGGER.info("RCManager received packet");
                sock.receive(packet);
                // Trim the packet to its actual length to avoid extra data being sent
                byte[] packetData = trimBuffer(packet.getData(), packet.getLength());
                packetQueue.add(packetData);
            } catch (IOException e) {
                LOGGER.error("Error receiving packet", e);
                sock.close();
                return;
            }
        }
    }

    /**
     * Trims the buffer to the actual size of the received data.
     */
    private byte[] trimBuffer(byte[] data, int length) {
        byte[] trimmedData = new byte[length];
        System.arraycopy(data, 0, trimmedData, 0, length);
        return trimmedData;
    }


    public InetSocketAddress getChannelAddress() {
        return (InetSocketAddress) sock.getLocalSocketAddress();
    }

    public static void setChannelServer(ChannelServer server) {
        channelServer = server;
    }

    public void addClient(InetSocketAddress clientAddress, ResourceClient client) {
        clients.add(client);
        LOGGER.info("Client added: " + clientAddress + ". Total clients: " + clients.size());
    }

    public void removeClient(InetSocketAddress clientAddress) {
        clients.removeIf(client -> client.getAddress() == clientAddress);
        LOGGER.info("Client removed: " + clientAddress + ". Total clients: " + clients.size());
        if (clients.isEmpty()) {
            channelServer.removeChannel(channelId);
        }
    }

    public void broadcast(byte[] packet) {
        LOGGER.info("Broadcasting packet " + packet.length);
        for (ResourceClient client : clients) {
            client.sendMessage(packet);
        }
    }

    public int getClientCount() {
        return clients.size();
    }

    public Collection<ResourceClient> getClients() {
        return clients;
    }

    public void stop() {
        sock.close();
    }

}
