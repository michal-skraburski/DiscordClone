package cis.strath.Common;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import cis.strath.Interface.ICompiledMessage;

public record Message(Identity identity, String content, LocalDateTime timestamp)
        implements Serializable, ICompiledMessage {

    public Message(Identity identity, String content) {
        this(identity, content, LocalDateTime.now());
    }

    @Override
    public String compile() {
        String time = timestamp.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        return identity.username() + " [" + time + "]: " + content;
    }

    @Override
    public String toString() {
        return compile();
    }
}
