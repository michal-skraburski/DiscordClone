package cis.strath.Interface;

import java.time.LocalDateTime;

public interface IMessage {
    Object username();

    Object content();

    LocalDateTime timestamp();
}
