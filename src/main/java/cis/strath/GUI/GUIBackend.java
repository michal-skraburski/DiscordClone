package cis.strath.GUI;

import cis.strath.Common.*;
import cis.strath.Interface.IClient;
import cis.strath.Interface.IMessage;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import cis.strath.ClientConnection;
import cis.strath.Audio.AudioChannel;

// Someone should think of a better name than this
public class GUIBackend implements IClient {
    private String SERVER_ADDRESS;
    private boolean running;

    public boolean isRunning() {
        return running;
    }

    private final Logger LOGGER = LogManager.getLogger(GUIBackend.class);

    public String getSERVER_ADDRESS() {
        return SERVER_ADDRESS;
    }

    public int getSERVER_PORT() {
        return SERVER_PORT;
    }

    public Thread getMessageListenerThread() {
        return messageListenerThread;
    }

    private Identity identity;

    @Override
    public Identity getIdentity() {
        return identity;
    }

    private int SERVER_PORT;
    private Socket socket;
    private Channel audioPlayer;
    private ObjectOutputStream outputStream;
    private ObjectInputStream inputStream;
    private Thread messageListenerThread;
    private WhiteboardState whiteboard;
    private MessageAwaitManager waitingForResponse;

    public GUIBackend(InetSocketAddress address, Identity identity) throws IOException {
        this.SERVER_ADDRESS = address.getHostString();
        this.SERVER_PORT = address.getPort();
        this.identity = identity;
        this.running = true;
        this.socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
        this.outputStream = new ObjectOutputStream(socket.getOutputStream());
        this.inputStream = new ObjectInputStream(socket.getInputStream());
        this.whiteboard = new WhiteboardState();
    }

    public String connect() throws IOException {
        try {
            // Send identity first
            this.outputStream.writeObject(identity);
            this.outputStream.flush();
            LOGGER.info("Writing identity");

            waitingForResponse = new MessageAwaitManager();
            waitingForResponse.on((IMessage msg) -> {
                if (msg instanceof WhiteboardMessage) {
                    WhiteboardMessage wbMsg = (WhiteboardMessage) msg;
                    if (wbMsg.getType() == WhiteboardMessage.Type.REQUEST_STATE) {
                        LOGGER.info("Got whiteboard state from server");
                        return true;
                    }
                }
                return false;
            }, (IMessage msg) -> {
                WhiteboardMessage wbMsg = (WhiteboardMessage) msg;

                whiteboard.handleWhiteboardMessage(wbMsg);
            });
            // Request initial whiteboard state
            sendMessage(new WhiteboardMessage(WhiteboardMessage.Type.REQUEST_STATE, null,
                    identity));

            return identity.username();
        } catch (Exception e) {
            LOGGER.error("Error connecting to the server: ", e);
            stop();
            throw new IOException(e);
        }
    }

    public Message generateMsg(String content) {
        return new Message(identity, content);
    }

    public void createAudioPlayer() throws IOException {
        if (waitingForResponse == null) {
            throw new IOException("No message manager found");
        }
        LOGGER.info("Creating audio player");
        audioPlayer = new AudioChannel();
        waitingForResponse.on((IMessage msg) -> {
            if (msg instanceof ChannelMessage chMsg) {
                ChannelEvent event = chMsg.getEvent();
                // TODO: Expand on possible responses
                if (event == ChannelEvent.CREATE || event == ChannelEvent.FAILURE) {
                    LOGGER.info("Got " + event.toString() + " event from server!");
                    return true;
                }
            }
            return false;
        }, (IMessage msg) -> {
            ChannelMessage chMsg = (ChannelMessage) msg;
            if (chMsg.getEvent() == ChannelEvent.FAILURE) {
                LOGGER.error("Failed to join channel");
                audioPlayer = null;
                return;
            }

            InetSocketAddress address = chMsg.getAddress();
            LOGGER.info("Joined channel with my ip address: " + audioPlayer.getAddress());
            audioPlayer.updateTarget(chMsg.getChannelId(), address);
            LOGGER.info("Created audio player with channelID " + chMsg.getChannelId());
            ((AudioChannel) audioPlayer).start();
        });
        LOGGER.info("Sending CREATE request to server");
        InetSocketAddress addr = (InetSocketAddress) audioPlayer.getAddress();
        // TODO: Simplify the channelMessage
        sendMessage(new ChannelMessage(ChannelEvent.CREATE, "-1", addr));
    }

    public void createAudioPlayer(String id) throws IOException {
        if (waitingForResponse == null) {
            throw new IOException("No message manager found");
        }
        audioPlayer = new AudioChannel();
        waitingForResponse.on((IMessage msg) -> {
            if (msg instanceof ChannelMessage chMsg) {
                ChannelEvent event = chMsg.getEvent();
                if (event == ChannelEvent.JOIN || event == ChannelEvent.FAILURE) { // TODO: Expand on possible response
                    LOGGER.info("Got " + event.toString() + " event from server!");
                    return true;
                }
            }

            return false;
        }, (IMessage msg) -> {
            ChannelMessage chMsg = (ChannelMessage) msg;
            if (chMsg.getEvent() == ChannelEvent.FAILURE) {
                LOGGER.error("Failed to join channel");
                audioPlayer = null;
                return;
            }
            InetSocketAddress address = chMsg.getAddress();
            audioPlayer.updateTarget(chMsg.getChannelId(), address);
            LOGGER.info("Created audio player");
            ((AudioChannel) audioPlayer).start();
        });

        LOGGER.info("Sending JOIN request to server");
        InetSocketAddress addr = (InetSocketAddress) audioPlayer.getAddress();
        sendMessage(new ChannelMessage(ChannelEvent.JOIN, id, addr));

    }

    @Override
    public void sendMessage(IMessage message) throws IOException {
        if (outputStream != null) {
            try {
                outputStream.writeObject(message);
            } catch (IOException e) {
                e.printStackTrace();
                stop();
                throw e;
            }
        }
    }

    public void listenForMessages(Consumer<IMessage> appendMessageToUI,
            BiConsumer<String, Exception> showError) {
        if (waitingForResponse == null) {
            LOGGER.error("Missing waitingForResponse");
            return;
        }
        Thread messageListener = new Thread(() -> {
            try {
                Object msg;
                // NOTE: This should be a bit more dynamic to be able to accept different bits
                // of classes
                while ((msg = inputStream.readObject()) != null) {
                    LOGGER.info("Getting TCP message from Server");
                    if (Thread.currentThread().isInterrupted()) {
                        LOGGER.info("Exiting message listener thread");
                        return;
                    }
                    if (msg instanceof IMessage) {
                        if (waitingForResponse.isWaiting()) {
                            LOGGER.info("Found Waiting for response");
                            Consumer<IMessage> response = waitingForResponse.findMatch((IMessage) msg);
                            if (response != null) {
                                response.accept((IMessage) msg);
                                continue;
                            }
                            LOGGER.info("Response accepted");
                        }
                        if (msg instanceof WhiteboardMessage) {
                            WhiteboardMessage wbMsg = (WhiteboardMessage) msg;
                            LOGGER.info("Writing whiteboard changes");
                            whiteboard.handleWhiteboardMessage(wbMsg);
                            continue;
                        }
                        if (msg instanceof BulkMessage) {
                            List<Message> msgs = ((BulkMessage) msg).messages();
                            msgs.forEach((historyMsg) -> appendMessageToUI.accept((IMessage) historyMsg));
                        } else {
                            appendMessageToUI.accept((IMessage) msg);
                        }
                    }
                }

                LOGGER.info("Escaped message listener loop");

            } catch (IOException e) {
                LOGGER.error(e);
                showError.accept("Connection lost: ", e);
                stop();
            } catch (ClassNotFoundException e) {
                LOGGER.error(e);
                showError.accept("Error recieving data: ", e);
                stop();
            }

        });
        this.messageListenerThread = messageListener;
        messageListener.start();

    }

    @Override
    public void receiveMessages() {
        try {
            Object message;
            try {
                while ((message = inputStream.readObject()) != null) {
                    System.out.println(((Message) message).content());
                }
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
                stop();
            }

        } catch (IOException e) {
            LOGGER.error("Connection closed.", e);
        } finally {
            stop();
        }
    }

    @Override
    public void stop() {
        running = false;
        try {
            outputStream.close();
        } catch (IOException e) {
            LOGGER.error("While closing: ", e);
        }
        try {
            inputStream.close();
        } catch (IOException e) {
            LOGGER.error("While closing: ", e);

        }
        disconnect();
    }

    @Override
    public void disconnect() {
        try {
            if (socket != null) {
                socket.close();
            }
            LOGGER.info("Disconnected from the server.");
        } catch (IOException e) {
            LOGGER.error("Error while disconnecting: ", e);
        }
    }

    public WhiteboardState getWhiteboard() {
        return this.whiteboard;
    }
}
