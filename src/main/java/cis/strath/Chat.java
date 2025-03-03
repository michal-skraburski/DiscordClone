package cis.strath;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import cis.strath.Common.Message;
import cis.strath.Interface.IChat;

public class Chat implements IChat {
    private ConcurrentLinkedQueue<Message> messages;

    public Chat() {
        messages = new ConcurrentLinkedQueue<>();
    }

    @Override
    public void addMessage(Message message) throws InterruptedException {
        messages.add(message);
    }

    @Override
    public Message getMessage() throws InterruptedException {
        return messages.poll();
    }

    public List<Message> getChatHistory() {
        List<Message> chatHistory = Arrays.asList(messages.toArray(new Message[0]));
        return chatHistory;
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
