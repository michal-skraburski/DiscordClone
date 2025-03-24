package cis.strath.Interface;

import java.time.LocalDateTime;

public interface IMessage {
    String username();
    String content();
    LocalDateTime timestamp();
}
