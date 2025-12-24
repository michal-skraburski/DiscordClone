package cis.strath.Common;

import cis.strath.Interface.IMessage;
import java.awt.Color;
import java.io.Serializable;
import java.time.LocalDateTime;

public class WhiteboardMessage extends SystemMessage {
    public enum Type {
        DRAW_PIXEL,
        DRAW_LINE,
        CLEAR,
        REQUEST_STATE
    }

    private final Type type;
    private final int x1;
    private final int y1;
    private final int x2;
    private final int y2;
    private final Color color;
    private final Color[][] state;
    private final Identity identity;
    private final LocalDateTime timestamp;

    public WhiteboardMessage(Type type, int x1, int y1, int x2, int y2, Color color, Identity identity) {
        super();
        this.type = type;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.color = color;
        this.state = null;
        this.identity = identity;
        this.timestamp = LocalDateTime.now();
    }

    public WhiteboardMessage(Type type, Color[][] state, Identity identity) {
        this.type = type;
        this.x1 = 0;
        this.y1 = 0;
        this.x2 = 0;
        this.y2 = 0;
        this.color = null;
        this.state = state;
        this.identity = identity;
        this.timestamp = LocalDateTime.now();
    }

    public Type getType() {
        return type;
    }

    public int getX1() {
        return x1;
    }

    public int getY1() {
        return y1;
    }

    public int getX2() {
        return x2;
    }

    public int getY2() {
        return y2;
    }

    public Color getColor() {
        return color;
    }

    public Color[][] getState() {
        return state;
    }

    public Identity getIdentity() {
        return identity;
    }

    @Override
    public String username() {
        return identity.username();
    }

    @Override
    public String content() {
        return String.format("Whiteboard operation: %s", type);
    }

    @Override
    public LocalDateTime timestamp() {
        return timestamp;
    }
}
