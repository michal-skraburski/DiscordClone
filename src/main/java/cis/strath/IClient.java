package cis.strath;

import java.io.IOException;

public interface IClient {
    String connect() throws IOException;

    void sendMessage(Message message) throws IOException;

    void receiveMessages();

    void disconnect();

    void stop();
}
