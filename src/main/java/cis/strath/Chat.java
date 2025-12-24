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
    private ConcurrentChatQueue<IMessage> messages;

    public Chat() {
        messages = new ConcurrentChatQueue<>();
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
        return messages.getChat();
//        List<IMessage> chatHistory = new ArrayList<>();
//        while (!messages.isEmpty()) {
//            chatHistory.add(messages.poll());
//        }
//        return chatHistory;
    }

    @Override
    public int getMessageCount() {
        return messages.size();
    }

    @Override
    public void displayMessages() {

        List<IMessage> chatHistory = getChatHistory();
        for (IMessage message : chatHistory) {
            System.out.println(message);
        }
    }
}
