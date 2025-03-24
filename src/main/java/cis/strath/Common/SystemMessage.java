package cis.strath.Common;

import java.io.Serializable;
import java.time.LocalDateTime;

import cis.strath.Interface.IMessage;

public record SystemMessage(String content)
        implements Serializable, IMessage {

    public SystemMessage(String content) {
        this.content = content;
    }

    public String compile() {
        return content;
    }

    @Override
    public String toString() {
        return compile();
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
