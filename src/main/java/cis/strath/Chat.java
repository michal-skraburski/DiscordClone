package cis.strath;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import cis.strath.Common.Message;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IMessage;

public class Chat implements IChat {

    // uses our own concurrentLinkedQueue
    private ConcurrentChatQueue<Message> messages;

    public Chat() {
        messages = new ConcurrentChatQueue<>();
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
        List<Message> chatHistory = new ArrayList<>();
        while (!messages.isEmpty()) {
            chatHistory.add(messages.poll());
        }
        return chatHistory;
    }

    @Override
    public int getMessageCount() {
        return messages.size();
    }

    @Override
    public void displayMessages() {

        List<Message> chatHistory = getChatHistory();
        for (Message message : chatHistory) {
            System.out.println(message);
        }
    }
}
