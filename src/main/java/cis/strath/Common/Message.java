package cis.strath.Common;

import java.io.Serializable;
import java.time.LocalDateTime;

public record Message(String username, String content, LocalDateTime timestamp) implements Serializable {

    public Message(String username, String content) {
        this(username, content, LocalDateTime.now());
    }
}
