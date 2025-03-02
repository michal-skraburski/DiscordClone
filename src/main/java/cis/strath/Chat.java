package cis.strath;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Chat implements IChat {
    private ConcurrentLinkedQueue<IMessage> messages;

    public Chat() {
        messages = new ConcurrentLinkedQueue<>();
    }


    @Override
    public void addMessage(String username, String content) throws InterruptedException {
        messages.add(new Message(username, content));
    }

    @Override
    public IMessage getMessage() throws InterruptedException {
        return messages.poll();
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
