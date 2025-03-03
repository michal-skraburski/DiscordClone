package cis.strath.Common;

import java.io.Serializable;

import cis.strath.Interface.IMessage;

public record SystemMessage(String content)
        implements Serializable, IMessage {

    public String compile() {
        return content;
    }

    @Override
    public String toString() {
        return compile();
    }
}
