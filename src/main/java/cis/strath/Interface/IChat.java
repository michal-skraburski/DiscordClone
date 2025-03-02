package cis.strath.Interface;

import cis.strath.Common.Message;

public interface IChat {
    void addMessage(Message message) throws InterruptedException;

    Message getMessage() throws InterruptedException;

    int getMessageCount();

    void displayMessages();
}
