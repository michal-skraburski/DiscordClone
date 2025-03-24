package cis.strath.Packet;

import java.io.IOException;
import java.net.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;

import cis.strath.Server;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ChannelServer {
    private static final Logger LOGGER = LogManager.getLogger(ChannelServer.class);
    private final ConcurrentHashMap<String, RCManager> channelList;
    public ChannelServer() {
        channelList = new ConcurrentHashMap<>();
        RCManager.setChannelServer(this);
    }
    public InetSocketAddress addChannel(String channelId, InetSocketAddress sockAddr) {
        RCManager rcManager = new RCManager(channelId);
        rcManager.addClient(sockAddr, new ResourceClient(channelId, sockAddr, rcManager));
        new Thread(rcManager).start();

        channelList.put(channelId, rcManager);
        return rcManager.getChannelAddress();
    }

    public void removeChannel(String channelId) {
        channelList.get(channelId);
        channelList.remove(channelId);
    }

    public InetSocketAddress removeClientFromChannel(String channelId, InetSocketAddress address) {

        if (channelList.containsKey(channelId)) {
            RCManager rcManager = channelList.get(channelId);
            // TODO: The user may not be in the client collection, add a better handler
            rcManager.removeClient(address);
            return rcManager.getChannelAddress();
        } else {
            return null;
        }

    }

    public InetSocketAddress addClientToChannel(String channelId, InetSocketAddress address) {
        if (channelList.containsKey(channelId)) {
            RCManager rcManager = channelList.get(channelId);
            // TODO: The user may already be in the client collection, add better handler
            rcManager.addClient(address, new ResourceClient(channelId, address, rcManager));
            return rcManager.getChannelAddress();
        } else {
            return null;
        }
    }

}
