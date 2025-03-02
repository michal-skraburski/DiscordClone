package cis.strath.Common;

import java.io.Serializable;

import cis.strath.Interface.ICompiledMessage;

public record SystemMessage(String content)
        implements Serializable, ICompiledMessage {

    @Override
    public String compile() {
        return content;
    }

    @Override
    public String toString() {
        return compile();
    }
}
