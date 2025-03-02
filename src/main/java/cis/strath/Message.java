package cis.strath;

import java.time.LocalDateTime;

public class Message implements IMessage{
    private String username;
    private String content;
    private LocalDateTime timeStamp;

    public Message(String username, String content) {
        this.username = username;
        this.content = content;
        this.timeStamp = LocalDateTime.now();
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public String getContent() {
        return content;
    }

    @Override
    public LocalDateTime getTimeStamp() {
        return timeStamp;
    }

    @Override
    public String toString() {
        return "Message [username=" + username + ", content=" + content + ", timeStamp=" + timeStamp + "]";
    }
}
