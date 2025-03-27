package cis.strath.Common;

import java.io.Serializable;
import java.time.LocalDateTime;

import cis.strath.Interface.IMessage;

public class SystemMessage implements Serializable, IMessage {
    Object content;

    public SystemMessage(Object content) {
        this.content = content;
    }

    public SystemMessage(String content) {
        this.content = content;
    }

    public Object compile() {
        return content;
    }

    @Override
    public String toString() {
        return compile().toString();
    }

    @Override
    public Object content() {
        return content;
    }

    @Override
    public String username() {
        return "System";
    }

    @Override
    public LocalDateTime timestamp() {
        return LocalDateTime.now();
    }
}
