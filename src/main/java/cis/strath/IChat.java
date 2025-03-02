package cis.strath;

import java.util.List;

public interface IChat {
    void addMessage(Message message) throws InterruptedException;

    Message getMessage() throws InterruptedException;

    int getMessageCount();

    void displayMessages();
}
