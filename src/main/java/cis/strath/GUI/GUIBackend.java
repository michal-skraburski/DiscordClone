package cis.strath.GUI;

import cis.strath.Common.*;
import cis.strath.Common.ChannelMessage.Type;
import cis.strath.Interface.IClient;
import cis.strath.Interface.IMessage;
import cis.strath.Packet.ClientState;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import cis.strath.Video.VideoChannel;
import cis.strath.Video.VideoSink;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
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
    private AudioChannel audioPlayer;
    private VideoChannel videoPlayer;
    private ObjectOutputStream outputStream;
    private ObjectInputStream inputStream;
    private Thread messageListenerThread;
    private WhiteboardState whiteboard;
    private MessageAwaitManager waitingForResponse;
    private Stage videoStage;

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

    public void createAudioPlayer(ChannelMessage.Type requestingType, Consumer<String> overwriteInput)
            throws IOException {
        waitingForResponse.on((IMessage msg) -> {
            if (msg instanceof ChannelMessage chMsg) {
                // WARN: A wild assumption is made here. Server will send a list of ClientStates
                // ONLY to the client requesting to JOIN, the rest of the clients currently
                // connected will not get this list. They recieve THIS client's state only.
                ChannelMessage.Event event = chMsg.getEvent();
                ChannelMessage.Type type = chMsg.getType();
                String chId = chMsg.getChannelId();
                if (requestingType != type) {
                    return false;
                }
                if (event == ChannelMessage.Event.CREATE || event == ChannelMessage.Event.FAILURE) {
                    LOGGER.info("Got " + event.toString() + " event from server!");
                    return true;
                }
            }

            return false;
        }, (IMessage msg) -> {
            ChannelMessage chMsg = (ChannelMessage) msg;
            if (chMsg.getEvent() == ChannelMessage.Event.FAILURE) {
                LOGGER.error("Failed to join channel");
                audioPlayer.close();
                audioPlayer = null;
                return;
            }
            overwriteInput
                    .accept("/joinChannel " + ChannelMessage.convertType(requestingType) + " " + chMsg.getChannelId());

        });

        LOGGER.info("Sending CREATE request to server, type {}", requestingType);
        sendMessage(new ChannelMessage(ChannelMessage.Event.CREATE, requestingType));
    }

    public void createAudioPlayer(ChannelMessage.Type requestingType, String id) throws IOException {
        if (waitingForResponse == null) {
            throw new IOException("No message manager found");
        }
        // LOGGER.info("Created audio player");

        ClientState clientState = null;
        videoStage = null;
        if (requestingType == ChannelMessage.Type.VOICE) {

            audioPlayer = new AudioChannel(id);
            clientState = new ClientState(identity, audioPlayer.getAddress());
        } else if (requestingType == ChannelMessage.Type.VIDEO) {
            ImageView localView = new ImageView();
            ImageView remoteView = new ImageView();
            videoStage = new Stage(); // Need this here so we can call it in the "on" method
            VideoSink videoSink = new VideoSink(remoteView);
            VideoSink localPlayback = new VideoSink(localView);
            VBox vbox = new VBox(
                    new Label("Local Feed:"), localView,
                    new Label("Remote Feed:"), remoteView);
            videoStage.setScene(new Scene(vbox, 700, 600));
            videoStage.setTitle("Video Chat");
            videoPlayer = new VideoChannel(id, videoSink, localPlayback);
            clientState = new ClientState(identity, videoPlayer.getAddress());
        }
        waitingForResponse.on((IMessage msg) -> {
            if (msg instanceof ChannelMessage chMsg) {
                // WARN: A wild assumption is made here. Server will send a list of ClientStates
                // ONLY to the client requesting to JOIN, the rest of the clients currently
                // connected will not get this list. They recieve THIS client's state only.
                ChannelMessage.Event event = chMsg.getEvent();
                ChannelMessage.Type type = chMsg.getType();
                String chId = chMsg.getChannelId();
                if (chMsg.getClientStates() != null && chMsg.getState() != null) {
                    throw new RuntimeException("A list of clients and a client state is sent!");
                }
                if (!chId.equals(id) && requestingType != type) {
                    return false;
                }
                if (event == ChannelMessage.Event.JOIN || event == ChannelMessage.Event.FAILURE) {
                    LOGGER.info("Got " + event.toString() + " event from server!");
                    return true;
                }
            }

            return false;
        }, (IMessage msg) -> {
            ChannelMessage chMsg = (ChannelMessage) msg;
            if (chMsg.getEvent() == ChannelMessage.Event.FAILURE) {
                LOGGER.error("Failed to join channel");
                audioPlayer.close();
                audioPlayer = null;
                return;
            }

            if (requestingType == ChannelMessage.Type.VIDEO) {
                Platform.runLater(() -> {
                    if (videoStage == null) {
                        LOGGER.error("Video stage is null");
                        return;
                    }
                    videoStage.show();
                    videoPlayer.extendChannelList(chMsg.getClientStates());
                    new Thread(videoPlayer).start();
                });
            } else if (requestingType == ChannelMessage.Type.VOICE) {
                audioPlayer.extendChannelList(chMsg.getClientStates());
                new Thread(audioPlayer).start();
            }
        });
        LOGGER.info("Sending JOIN request to server");
        sendMessage(new ChannelMessage(ChannelMessage.Event.JOIN, requestingType, id, clientState));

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
                        if (msg instanceof ChannelMessage) {
                            ChannelMessage chMsg = (ChannelMessage) msg;
                            SystemMessage processedMsg = handleChannelMessage(chMsg);
                            LOGGER.info("New Channel Message! ProcessedMessage is {}",
                                    processedMsg == null ? "null" : "not null");
                            if (processedMsg != null) {
                                appendMessageToUI.accept((IMessage) processedMsg);
                            }

                            continue;
                        }
                        if (msg instanceof WhiteboardMessage) {
                            WhiteboardMessage wbMsg = (WhiteboardMessage) msg;
                            LOGGER.info("Writing whiteboard changes");
                            whiteboard.handleWhiteboardMessage(wbMsg);
                            continue;
                        }
                        if (msg instanceof BulkMessage) {
                            List<IMessage> msgs = ((BulkMessage) msg).messages();
                            msgs.forEach((historyMsg) -> appendMessageToUI.accept((IMessage) historyMsg));
                        } else {
                            appendMessageToUI.accept((IMessage) msg);
                        }
                    }
                }

                LOGGER.info("Escaped message listener loop");

            } catch (IOException e) {
                LOGGER.error("Error during connection:", e);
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

    public SystemMessage handleChannelMessage(ChannelMessage chMsg) {
        ChannelMessage.Event event = chMsg.getEvent();
        if (event == ChannelMessage.Event.CREATE) {
            return new SystemMessage("New channel: " + chMsg.getChannelId());
        }
        if (event == ChannelMessage.Event.JOIN) {

            if (audioPlayer != null && audioPlayer.getChannelId().equals(chMsg.getChannelId())) {
                if (chMsg.getState() == null) {
                    LOGGER.fatal("Got Channel Event JOIN, but no STATE!");
                }
                if (chMsg.getType() == ChannelMessage.Type.VOICE) {
                    LOGGER.info("Joining audio channel");
                    audioPlayer.addChannel(chMsg.getState());
                    return new SystemMessage("New user joined the channel.");
                }
            } else if (audioPlayer != null) {
                LOGGER.warn("Audio player is not null");
            } else {
                LOGGER.warn("Channel ID does not match audio player's channel ID");
            }
            if (videoPlayer != null && videoPlayer.getChannelId().equals(chMsg.getChannelId())) {
                if (chMsg.getState() == null) {
                    LOGGER.fatal("Got Channel Event JOIN, but no STATE!");
                }
                if (chMsg.getType() == ChannelMessage.Type.VIDEO) {
                    LOGGER.info("Joining video channel");
                    videoPlayer.addChannel(chMsg.getState());
                    return new SystemMessage("New user joined the channel.");
                }
            } else if (videoPlayer != null) {
                LOGGER.warn("Video player is not null, channel Id's are {} and {} ", chMsg.getChannelId(),
                        videoPlayer.getChannelId());
            } else {
                LOGGER.warn("Channel ID does not match video player's channel ID");
            }
            return new SystemMessage("New user joined a channel: " + chMsg.getChannelId());
        }
        if (event == ChannelMessage.Event.LEAVE) {
            if (audioPlayer != null && audioPlayer.getChannelId().equals(chMsg.getChannelId())) {
                if (chMsg.getState() == null) {
                    LOGGER.fatal("Got Channel Event LEAVE, but no STATE!");
                }
                if (chMsg.getType() == ChannelMessage.Type.VOICE) {
                    LOGGER.info("Leaving audio channel");
                    audioPlayer.removeChannel(chMsg.getState());
                    return new SystemMessage("User left the channel. ");
                }
            } else if (audioPlayer != null) {
                LOGGER.warn("Audio player is not null");
            } else {
                LOGGER.warn("Channel ID does not match audio player's channel ID");
            }
            if (videoPlayer != null && videoPlayer.getChannelId() == chMsg.getChannelId()) {
                if (chMsg.getState() == null) {
                    LOGGER.fatal("Got Channel Event LEAVE, but no STATE!");
                }
                if (chMsg.getType() == ChannelMessage.Type.VIDEO) {
                    LOGGER.info("Leaving video channel");
                    videoPlayer.removeChannel(chMsg.getState());
                    return new SystemMessage("User left the channel. ");
                }
            } else if (videoPlayer != null) {
                LOGGER.warn("Video player is not null, channelId's are {} and {} ", chMsg.getChannelId(),
                        videoPlayer.getChannelId());
            } else {
                LOGGER.warn("Channel ID does not match video player's channel ID");
            }
            return new SystemMessage("User left a channel: " + chMsg.getChannelId());
        }
        return null;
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
        if (audioPlayer != null) {
            audioPlayer.close();
        }
        if (videoPlayer != null) {
            videoPlayer.close();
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
