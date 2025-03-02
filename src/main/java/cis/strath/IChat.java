package cis.strath;

import java.util.List;

public interface IChat {
    void addMessage(String username, String content) throws InterruptedException;

    Message getMessage() throws InterruptedException;

    int getMessageCount();

    void displayMessages();
}
