package cis.strath;

public interface IClient {
    void connect();
    void sendMessage(String message);
    void receiveMessages();
    void disconnect();
}
