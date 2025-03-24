package cis.strath.Packet;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetSocketAddress;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.Channel;

public class ResourceClient extends Channel {
    private static final Logger LOGGER = LogManager.getLogger(ResourceClient.class);
    private final RCManager rcManager;
    public ResourceClient(String id, InetSocketAddress addr, RCManager manager) {
        super(id, addr);
        this.rcManager = manager;
        new Thread(()->onMessageReceived(null)).start();
    }

    private void sendMessage(DatagramPacket packet) {
        try {
            LOGGER.info("Sending message to " + address);
            socket.send(packet);
        } catch (IOException e) {
            LOGGER.error("Error while trying to send a packet", e);
        }
    }

    public void sendMessage(byte[] data) {
        DatagramPacket packet = new DatagramPacket(data, data.length, address);
        this.sendMessage(packet);

    }



    @Override
    public void onMessageReceived(Consumer<Channel> fn) {

    }

    @Override
    public void onMessageSent(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onMessageSent'");
    }

    @Override
    public void onMessageError(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onMessageError'");
    }

    @Override
    public void onChannelError(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onChannelError'");
    }

    @Override
    public void onChannelClose(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onChannelClose'");
    }

}
