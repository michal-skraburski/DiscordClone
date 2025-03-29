package cis.strath.Common;

import java.net.InetSocketAddress;
import java.util.List;

import cis.strath.Packet.ClientState;

public class ChannelMessage extends SystemMessage {
    private String channelId;
    private ClientState state;

    public ClientState getState() {
        return state;
    }

    private List<ClientState> clientStates;

    public List<ClientState> getClientStates() {
        return clientStates;
    }

    public enum Event {
        JOIN, LEAVE, CREATE, FAILURE
    }

    public ChannelMessage.Event getEvent() {
        return (ChannelMessage.Event) content;
    }

    public List<InetSocketAddress> getSocketAddresses() {
        if (getEvent() == Event.CREATE) {
            return clientStates.stream().map(ClientState::getUdpAddress).toList();
        } else {
            // Do not pass socketAddresses if the event is not CREATE
            // Keep the sockets in sync.
            return null;
        }
    }

    public InetSocketAddress getAddress() {
        return state.getUdpAddress();
    }

    public String getChannelId() {
        return channelId;
    }

    public ChannelMessage(Event event) {
        super(event);
    }

    public ChannelMessage(Event event, String channelId) {
        super(event);
        this.channelId = channelId;
    }

    public ChannelMessage(Event event, String channelId, List<ClientState> clientStates) {
        super(event);
        this.state = null;
        this.channelId = channelId;
        this.clientStates = clientStates;
    }

    public ChannelMessage(ChannelMessage.Event event, String channelId, ClientState state) {
        super(event);
        this.channelId = channelId;
        this.state = state;
        this.clientStates = null;
    }
}
