package cis.strath.Packet;

import java.io.Serializable;
import java.net.InetSocketAddress;

import cis.strath.Common.Identity;

public class ClientState implements Serializable {
    protected Identity identity;

    public ClientState(Identity identity, InetSocketAddress udpAddress) {
        this.identity = identity;
        this.udpAddress = udpAddress;
    }

    public void setUdpAddress(InetSocketAddress udpAddress) {
        this.udpAddress = udpAddress;
    }

    protected InetSocketAddress udpAddress;

    public Identity getIdentity() {
        return identity;
    }

    public InetSocketAddress getUdpAddress() {
        return udpAddress;
    }

    public void setIdentity(Identity identity) {
        this.identity = identity;
    }

    public void updateClientState(ClientState cs) {
        this.identity = cs.getIdentity();
        this.udpAddress = cs.getUdpAddress();
    }
}
