package cis.strath.Common;

public class ChannelMessage extends SystemMessage {
    private String channelId;
    private int port;
    private String address;

    public int getPort() {
        return port;
    }

    public ChannelEvent getEvent() {
        return (ChannelEvent) content;
    }

    public String getAddress() {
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

    public ChannelMessage(ChannelEvent event, String channelId, String address, int port) {
        super(event);
        this.channelId = channelId;
        this.port = port;
        this.address = address;
    }
}
