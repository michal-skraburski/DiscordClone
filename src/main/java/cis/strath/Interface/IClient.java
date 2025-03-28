package cis.strath.Interface;

import java.io.IOException;

import cis.strath.Common.Identity;

public interface IClient {
    String connect() throws IOException;

    void sendMessage(IMessage message) throws IOException;

    Identity getIdentity();

    void receiveMessages();

    void disconnect();

    void stop();
}
