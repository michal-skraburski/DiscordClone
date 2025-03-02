package cis.strath;

import java.net.InetSocketAddress;

public interface IClientConnection extends Runnable {
    void sendMessage(IMessage message);
    String getUsername();
    InetSocketAddress getAddress();
}
