package cis.strath.Common;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

import cis.strath.Interface.IMessage;

public record BulkMessage(List<IMessage> messages) implements Serializable, IMessage {

    @Override
    public String username() {
        return "";
    }

    @Override
    public String content() {
        return "";
    }

    @Override
    public LocalDateTime timestamp() {
        return null;
    }
}
