package cis.strath.Common;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import cis.strath.Interface.IMessage;

public record FileMessage(Identity identity, String fileName, byte[] fileData, LocalDateTime timestamp)
        implements Serializable, IMessage {

    public FileMessage(Identity identity, String fileName, byte[] fileData) {
        this(identity, fileName, fileData, LocalDateTime.now());
    }

    public String compile() {
        String time = timestamp.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        return identity.username() + " [" + time + "]: sent file " + fileName + " (" + fileData.length + " bytes)";
    }

    @Override
    public String toString() {
        return compile();
    }

    @Override
    public Object username() {
        return identity.username();
    }

    @Override
    public Object content() {
        return compile();
    }
}
