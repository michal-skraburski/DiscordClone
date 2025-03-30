package cis.strath.Packet;

import java.io.Serializable;
import java.net.InetSocketAddress;

import cis.strath.Common.Identity;

public class ClientState implements Serializable {
    private Identity identity;
    private InetSocketAddress audioAddress;
    private InetSocketAddress videoAddress;

    public ClientState(Identity identity, InetSocketAddress audioAddress, InetSocketAddress videoAddress) {
        this.identity = identity;
        this.audioAddress = audioAddress;
        this.videoAddress = videoAddress;
    }

    public ClientState(Identity identity, InetSocketAddress audioAddress) {
        this(identity, audioAddress, null);
    }

    public void setUdpAddress(InetSocketAddress udpAddress) {
        this.udpAddress = udpAddress;
    }

    protected InetSocketAddress udpAddress;

    public Identity getIdentity() {
        return identity;
    }

    public InetSocketAddress getAudioAddress() {
        return audioAddress;
    }

    public InetSocketAddress getVideoAddress() {
        return videoAddress;
    }

    public void setIdentity(Identity identity) {
        this.identity = identity;
    }

//    public void updateClientState(ClientState cs) {
//        this.identity = cs.getIdentity();
//        this.udpAddress = cs.getUdpAddress();
//    }
}
