package cis.strath.Common;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Packet.ClientState;

public abstract class MultiChannel extends Channel {
    private final static Logger LOGGER = LogManager.getLogger(MultiChannel.class);
    private List<ClientState> channels;

    public MultiChannel(String id) {
        super();
        this.id = id;
        this.channels = new CopyOnWriteArrayList<>();
    }

    public MultiChannel(String id, int port) {
        super(port);
        this.id = id;
        this.channels = new CopyOnWriteArrayList<>();
    }

    public MultiChannel(String id, List<ClientState> newChannels) {
        super();
        this.id = id;
        this.channels = new CopyOnWriteArrayList<ClientState>(channels);
    }

    public MultiChannel(String id, List<ClientState> newChannels, int port) {
        super(port);
        this.id = id;
        this.channels = new CopyOnWriteArrayList<ClientState>(channels);
    }

    public void addChannel(ClientState channel) {
        this.channels.add(channel);
    }

    public void removeChannel(ClientState channel) {
        this.channels.remove(channel);
    }

    public void extendChannelList(List<ClientState> newChannels) {
        this.channels.addAll(newChannels);
    }

//    public void broadcast(byte[] message) {
//        int clientCount = 0;
//        for (ClientState channel : channels) {
//            LOGGER.fatal("Sending message to channel {}, {}", channel.getUdpAddress(), clientCount);
//            clientCount++;
//            try {
//                this.sendMessage(message, channel.getUdpAddress());
//            } catch (Exception e) {
//                LOGGER.error("Failed to send message to channel {}", channel, e);
//            }
//        }
//    }

    public void sendAudioData(byte[] data) throws IOException {
        for (ClientState channel : channels) {
            this.sendMessage(data, channel.getAudioAddress());
        }
    }

    public void sendVideoData(byte[] data) throws IOException {
        for (ClientState channel : channels) {
            this.sendMessage(data, channel.getVideoAddress());
        }
    }

    @Override
    public void close() {
        super.close();
        channels.clear();
    }

}
