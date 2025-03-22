package cis.strath.Common;

import java.util.function.Consumer;

// https://stackoverflow.com/questions/29945627/java-8-lambda-void-argument
public class AudioChannel {
    public String name;

    public void onMessageReceived(Consumer<AudioChannel> fn) {

    }

    public void onMessageSent(Runnable fn) {

    }

    public void onMessageError(Runnable fn) {

    }

    public void onChannelError(Runnable fn) {

    }

    public void onChannelClose(Runnable fn) {

    }

}
