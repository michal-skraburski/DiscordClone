package cis.strath;

import java.time.LocalDateTime;

public interface IMessage {
    String getUsername();
    String getContent();
    LocalDateTime getTimeStamp();
}
