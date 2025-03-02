package cis.strath.Interface;

import java.net.InetSocketAddress;

import cis.strath.Common.Identity;
import cis.strath.Common.Message;

public interface IClientConnection extends Runnable {
    void sendMessage(Message message);

    Identity getIdentity();

    InetSocketAddress getAddress();
}
