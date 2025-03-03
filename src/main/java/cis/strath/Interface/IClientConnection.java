package cis.strath.Interface;

import java.net.InetSocketAddress;

import cis.strath.Common.Identity;

public interface IClientConnection extends Runnable {
    void sendMessage(IMessage message);

    Identity getIdentity();

    InetSocketAddress getAddress();
}
