package cis.strath;

import java.time.LocalDateTime;

public record Message(String username, String content, LocalDateTime timestamp) {

    public Message(String username, String content) {
        this(username, content, LocalDateTime.now());
    }
}
