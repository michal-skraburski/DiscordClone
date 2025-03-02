package cis.strath;

public interface IClient {
    String connect();

    void sendMessage(Message message);

    void receiveMessages();

    void disconnect();

    void stop();
}
