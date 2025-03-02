package cis.strath;

import java.net.InetSocketAddress;

import cis.strath.Common.Identity;

public interface IClientConnection extends Runnable {
    void sendMessage(Message message);

    Identity getIdentity();

    InetSocketAddress getAddress();
}
