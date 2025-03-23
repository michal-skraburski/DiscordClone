package cis.strath.Common;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// https://stackoverflow.com/questions/29945627/java-8-lambda-void-argument
public abstract class Channel {
    private static final Logger LOGGER = LogManager.getLogger(Channel.class);
    protected String id; // Also, the name I suppose
    protected DatagramSocket socket;
    protected InetSocketAddress address;

    public Channel(String id, InetSocketAddress address) {
        this.address = address;
        this.id = id;
        try {
            socket = new DatagramSocket(address);
            // Not TCP connection/handshake, only provides port and address locking for UDP
            socket.connect(address.getAddress(), address.getPort());
        } catch (Exception e) {
            LOGGER.error("Failed to get socket!", e);
        }
    }

    public abstract void onMessageReceived(Consumer<Channel> fn);

    public abstract void onMessageSent(Runnable fn);

    public abstract void onMessageError(Runnable fn);

    public abstract void onChannelError(Runnable fn);

    public abstract void onChannelClose(Runnable fn);

}
