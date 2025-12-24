package cis.strath.Interface;

import java.net.InetSocketAddress;
import java.io.IOException;

import cis.strath.Common.Identity;
import cis.strath.Common.WhiteboardState;

public interface IClientConnection extends Runnable {
    void sendMessage(IMessage message) throws IOException;

    void run();

    void disconnect();

    InetSocketAddress getUDPAddress();

    void sendMessage(Object message);

    Identity getIdentity();

    InetSocketAddress getAddress();

}
