package cis.strath;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import cis.strath.Common.Message;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IMessage;

public class Chat implements IChat {
    private ConcurrentLinkedQueue<IMessage> messages;

    public Chat() {
        messages = new ConcurrentLinkedQueue<>();
    }

    @Override
    public void addMessage(IMessage message) throws InterruptedException {
        messages.add(message);
    }

    @Override
    public IMessage getMessage() throws InterruptedException {
        return messages.poll();
    }

    public List<IMessage> getChatHistory() {
        List<IMessage> chatHistory = Arrays.asList(messages.toArray(new IMessage[0]));
        return chatHistory;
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
