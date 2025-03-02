package cis.strath.Common;

import java.io.Serializable;

public record Identity(String username) implements Serializable {

    @Override
    public String toString() {
        return username;
    }

}
