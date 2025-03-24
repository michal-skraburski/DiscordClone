package cis.strath.Common;

import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.function.Consumer;

import cis.strath.Server;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// https://stackoverflow.com/questions/29945627/java-8-lambda-void-argument
public abstract class Channel {
    private static final Logger LOGGER = LogManager.getLogger(Channel.class);
    protected String id; // Also, the name I suppose
    protected DatagramSocket socket;
    protected InetSocketAddress address;


    public Channel() {
        try {
            socket = new DatagramSocket(0, Server.getLocalAddress());
            // Not TCP connection/handshake, only provides port and address locking for UDP
            // socket.connect(address.getAddress(), address.getPort());
        } catch (Exception e) {
            LOGGER.error("Failed to get socket!", e);
        }
    }

    public void updateTarget(String id, InetSocketAddress address) {
        LOGGER.info("Updating target for channel " + id);
        this.id = id;
        this.address = address;
    }

    @Deprecated
    public Channel(String id, InetSocketAddress address) {
        updateTarget(id,address);
        try {
            socket = new DatagramSocket(0, Server.getLocalAddress());
            // Not TCP connection/handshake, only provides port and address locking for UDP
            socket.connect(address.getAddress(), address.getPort());
        } catch (Exception e) {
            LOGGER.error("Failed to get socket!", e);
        }
    }
    public SocketAddress getAddress() {
        return socket.getLocalSocketAddress();
    }


    public abstract void onMessageReceived(Consumer<Channel> fn);

    public abstract void onMessageSent(Runnable fn);

    public abstract void onMessageError(Runnable fn);

    public abstract void onChannelError(Runnable fn);

    public abstract void onChannelClose(Runnable fn);

}
