package cis.strath.GUI;

import java.nio.channels.Channel;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Function;

import cis.strath.Common.ChannelEvent;
import cis.strath.Common.ChannelMessage;
import cis.strath.Interface.IMessage;

public class MessageAwaitManager {
    // TODO: Change this to support a bit concurrency
    private HashMap<Function<IMessage, Boolean>, Consumer<IMessage>> waitingList;

    public MessageAwaitManager() {
        this.waitingList = new HashMap<>();
    }

    public Consumer<IMessage> findMatch(IMessage message) {
        for (Entry<Function<IMessage, Boolean>, Consumer<IMessage>> entry : waitingList.entrySet()) {
            if (entry.getKey().apply(message)) {
                // AKA, is this the item you want?
                return waitingList.remove(entry.getKey());
            }
        }

        return null;
    }

    public boolean isWaiting() {
        return !waitingList.isEmpty();
    }

    public void on(Function<IMessage, Boolean> x, Consumer<IMessage> y) {
        waitingList.put(x, y);
    }

}
