package cis.strath.Interface;

import java.util.List;

import cis.strath.Common.Message;

public interface IChat {
    void addMessage(IMessage message) throws InterruptedException;

    IMessage getMessage() throws InterruptedException;

    List<IMessage> getChatHistory();

    int getMessageCount();

    void displayMessages();
}
