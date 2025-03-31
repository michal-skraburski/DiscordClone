package cis.strath;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.LinkedList;

import cis.strath.Common.Message;
import cis.strath.Interface.IChat;

public class BrokenChat implements IChat {
    private LinkedList<Message> messages;

    public BrokenChat() {
        messages = new LinkedList<>();
    }

    @Override
    public void addMessage(Message message) throws InterruptedException {
        Thread.sleep(10);
        messages.add(message);
    }

    @Override
    public Message getMessage() throws InterruptedException {
        Thread.sleep(10);
        return messages.poll();
    }

    public List<Message> getChatHistory() {
        return Arrays.asList(messages.toArray(new Message[0]));
    }

    @Override
    public int getMessageCount() {
        return messages.size();
    }

    @Override
    public void displayMessages() {
        for (Message message : messages) {
            System.out.println(message);
        }
    }
}