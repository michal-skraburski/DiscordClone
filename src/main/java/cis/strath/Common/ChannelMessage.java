package cis.strath.Common;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Objects;

import cis.strath.Packet.ClientState;

public class ChannelMessage extends SystemMessage {
    private String channelId;
    private ClientState state;
    private Type type; // WARN: Cannot be null

    public ClientState getState() {
        return state;
    }

    private List<ClientState> clientStates;

    public List<ClientState> getClientStates() {
        return clientStates;
    }

    // WARN: UDP packets are not guaranteed to be delivered.
    public enum Type {
        VIDEO, VOICE
    }

    public static String convertType(ChannelMessage.Type type) {
        return switch (type) {
            case VIDEO -> "video";
            case VOICE -> "voice";
        };
    }

    public enum Event {
        JOIN, LEAVE, CREATE, FAILURE
    }

    public ChannelMessage.Event getEvent() {
        return (ChannelMessage.Event) content;
    }

//    public List<InetSocketAddress> getSocketAddresses() {
//        if (getEvent() == Event.CREATE) {
//            return clientStates.stream().map(ClientState::getUdpAddress).toList();
//        } else {
//            // Do not pass socketAddresses if the event is not CREATE
//            // Keep the sockets in sync.
//            return null;
//        }
//    }
//
//    public InetSocketAddress getAddress() {
//        return state.getUdpAddress();
//    }

    public String getChannelId() {
        return channelId;
    }

    public ChannelMessage(Event object) throws Exception {
        super(object); // WARN: This now needs to be illegal
        throw new Exception("Cannot create ChannelMessage from object");
    }

    public ChannelMessage(Object object) throws Exception {
        super(object);
        throw new Exception("Cannot create ChannelMessage from object");
    }

    public ChannelMessage(Event event, Type type) {
        super(event);
        this.type = type;
        Objects.requireNonNull(type);
        Objects.requireNonNull(event);
    }

    public ChannelMessage(Event event, Type type, String channelId) {
        this(event, type);
        this.channelId = channelId;
        Objects.requireNonNull(event);
    }

    public ChannelMessage(Event event, Type type, String channelId, List<ClientState> clientStates) {
        this(event, type, channelId);
        this.state = null;
        this.clientStates = clientStates;
    }

    public ChannelMessage(Event event, Type type, String channelId, ClientState state) {
        this(event, type, channelId);
        this.state = state;
        this.clientStates = null;
    }

    public Type getType() {
        return type;
    }
}
