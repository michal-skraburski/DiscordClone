package cis.strath.Interface;

import java.io.IOException;

import cis.strath.Common.Message;

public interface IClient {
    String connect() throws IOException;

    void sendMessage(IMessage message) throws IOException;

    void receiveMessages();

    void disconnect();

    void stop();
}
