package cis.strath.Common;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.function.Consumer;

import cis.strath.Server;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// https://stackoverflow.com/questions/29945627/java-8-lambda-void-argument
public abstract class Channel implements Runnable {
    private static final Logger LOGGER = LogManager.getLogger(Channel.class);
    protected String id; // Also, the name I suppose
    protected DatagramSocket socket;
    protected InetSocketAddress address;

    public Channel() {
        try {
            socket = new DatagramSocket(0, Server.getLocalAddress());
            socket.setReuseAddress(true);
            // Not TCP connection/handshake, only provides port and address locking for UDP
            // socket.connect(address.getAddress(), address.getPort());
        } catch (Exception e) {
            LOGGER.error("Failed to get socket!", e);
        }
    }

    public Channel(int port) {
        try {
            this.socket = new DatagramSocket(port);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create socket", e);
        }
    }

    @Override
    public abstract void run();

    public void sendMessage(byte[] message, InetSocketAddress target) throws IOException {
        this.socket.send(new DatagramPacket(message, message.length, target));
    }

    public InetSocketAddress getAddress() {
        return (InetSocketAddress) socket.getLocalSocketAddress();
    }

    public String getChannelId() {
        return id;
    }

    public void close() {
        socket.close();
    }

}
