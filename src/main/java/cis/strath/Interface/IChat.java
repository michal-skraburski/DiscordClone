package cis.strath.Interface;

import java.util.List;

import cis.strath.Common.Message;

public interface IChat {
    void addMessage(Message message) throws InterruptedException;

    Message getMessage() throws InterruptedException;

    List<Message> getChatHistory();

    int getMessageCount();

    void displayMessages();
}
