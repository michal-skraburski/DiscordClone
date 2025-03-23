package cis.strath.Packet;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.CapturePacket;
import cis.strath.Common.Channel;

public class ResourceClient extends Channel {
    private static final Logger LOGGER = LogManager.getLogger(ResourceClient.class);

    public ResourceClient(String id, InetSocketAddress addr) {
        super(id, addr);
    }

    public void sendMessage(CapturePacket unwrappedPacket) {
        byte[] wrappedPacket = unwrappedPacket.makePackage();
        DatagramPacket packet = new DatagramPacket(wrappedPacket, wrappedPacket.length, address);
        this.sendMessage(packet);
    }

    private void sendMessage(DatagramPacket packet) {
        try {
            socket.send(packet);
        } catch (IOException e) {
            LOGGER.error("Error while trying to send a packet", e);
        }
    }

    public void sendMessage(byte[] data) {
        CapturePacket unwrappedPacket = new CapturePacket(data, id);
        byte[] wrappedPacket = unwrappedPacket.makePackage();
        DatagramPacket packet = new DatagramPacket(wrappedPacket, wrappedPacket.length, address);
        this.sendMessage(packet);
    }

    public SocketAddress getAddress() {
        return socket.getRemoteSocketAddress();
    }

    @Override
    public void onMessageReceived(Consumer<Channel> fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onMessageReceived'");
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
