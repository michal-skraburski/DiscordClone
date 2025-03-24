package cis.strath.Common;

import java.net.InetAddress;
import java.net.InetSocketAddress;

public class ChannelMessage extends SystemMessage {
    private String channelId;
    private InetSocketAddress address;

    public ChannelEvent getEvent() {
        return (ChannelEvent) content;
    }

    public InetSocketAddress getAddress() {
        return address;
    }

    public String getChannelId() {
        return channelId;
    }

    public ChannelMessage(ChannelEvent event) {
        super(event);
    }

    public ChannelMessage(ChannelEvent event, String channelId) {
        super(event);
        this.channelId = channelId;
    }

    public ChannelMessage(ChannelEvent event, String channelId, InetSocketAddress address) {
        super(event);
        this.channelId = channelId;
        this.address = address;
    }
}
