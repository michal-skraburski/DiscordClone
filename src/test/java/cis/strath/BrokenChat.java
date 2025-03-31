package cis.strath;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.LinkedList;

import cis.strath.Common.Message;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IMessage;

public class BrokenChat implements IChat {
    private LinkedList<IMessage> messages;

    public BrokenChat() {
        messages = new LinkedList<>();
    }

    @Override
    public void addMessage(IMessage message) throws InterruptedException {
        Thread.sleep(10);
        messages.add(message);
    }

    @Override
    public IMessage getMessage() throws InterruptedException {
        Thread.sleep(10);
        return messages.poll();
    }

    public List<IMessage> getChatHistory() {
        return Arrays.asList(messages.toArray(new Message[0]));
    }

    @Override
    public int getMessageCount() {
        return messages.size();
    }

    @Override
    public void displayMessages() {
        for (IMessage message : messages) {
            System.out.println(message);
        }
    }
}