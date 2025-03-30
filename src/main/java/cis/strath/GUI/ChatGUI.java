package cis.strath.GUI;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.*;
import cis.strath.Interface.IMessage;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ChatGUI extends Application {

    private GUIBackend client;
    private ListView<String> chatList;
    private TextField messageInput;
    private Window window;
    private WhiteboardCanvas whiteboard;

    private static final InetSocketAddress SOCKET_ADDRESS = new InetSocketAddress("localhost", 12345);
    private static final Logger LOGGER = LogManager.getLogger(ChatGUI.class);

    @Override
    public void start(Stage primaryStage) {
        // Generate a default name
        String defaultName = "Anonymous" + ((int) (Math.random() * 1000));
        TextInputDialog nameDialog = new TextInputDialog(defaultName);
        nameDialog.setTitle("Chat Name");
        nameDialog.setHeaderText("Enter your chat name:");
        Optional<String> result = nameDialog.showAndWait();
        String clientName = result.orElse(defaultName);

        // Set up GUI
        chatList = new ListView<>();
        messageInput = new TextField();
        messageInput.setPromptText("Enter your message here...");

        HBox.setHgrow(messageInput, Priority.ALWAYS);
        messageInput.setOnAction(e -> handleUserSend());

        Button sendButton = new Button("Send");
        sendButton.setOnAction(e -> handleUserSend());

        HBox bottomBox = new HBox(5, messageInput, sendButton);

        SplitPane splitPane = new SplitPane();
        splitPane.setDividerPositions(0.3); // 30% for chat, 70% for whiteboard

        BorderPane chatPane = new BorderPane();
        chatPane.setCenter(chatList);
        chatPane.setBottom(bottomBox);

        try {
            this.client = new GUIBackend(SOCKET_ADDRESS, new Identity(clientName));
            this.client.connect();
            this.client.listenForMessages((IMessage msg) -> appendMessageToUI(msg),
                    (String msg, Exception e) -> showError(msg, e));
            whiteboard = new WhiteboardCanvas(client.getWhiteboard(), client);
        } catch (IOException e) {
            LOGGER.error(e);
            showError("Error connecting to the server: ", e);
            stop();
        }

        splitPane.getItems().addAll(chatPane, whiteboard);

        BorderPane root = new BorderPane();
        root.setCenter(splitPane);

        Scene scene = new Scene(root, 1200, 800);
        primaryStage.setTitle("ChatGUI - " + clientName);
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(event -> {
            window = null;
            try {
                this.stop();
            } catch (Exception e) {
                LOGGER.error(e);
            }
            Platform.exit();
        });
        window = primaryStage;

        primaryStage.show();

    }

    private ChannelMessage.Type validateChannelType(String type) {
        return switch (type.toLowerCase()) {
            case "voice" -> ChannelMessage.Type.VOICE;
            case "audio" -> ChannelMessage.Type.VOICE;
            case "video" -> ChannelMessage.Type.VIDEO;
            default -> null;
        };
    }

    private void inputBoxOverwrite(String text) {
        messageInput.clear();
        messageInput.setText(text);
    }

    private void handleUserSend() {
        String content = messageInput.getText().trim();
        if (content.startsWith("/")) { // This is a command
            content = content.substring(1);
            String[] args = content.split(" "); // [0] is command
            LOGGER.info("Command: ", args[0]);
            try {
                switch (args[0]) {
                    case "createChannel":
                        if (args.length > 1) {
                            ChannelMessage.Type type = validateChannelType(args[1]);
                            if (type != null) {
                                client.createAudioPlayer(type, this::inputBoxOverwrite);
                            } else {
                                showError("Type arg is not valid, must be 'video' or 'voice'", new Exception());
                            }
                        } else {
                            showError("Args are invalid, usage: createChannel <type>", new Exception());
                        }
                        break;
                    case "joinChannel":
                        if (args.length > 1) {
                            LOGGER.info("Joining channel: {}", args[2]);

                            ChannelMessage.Type type = validateChannelType(args[1]);
                            if (type != null) {
                                client.createAudioPlayer(type, args[2]);
                            } else {
                                showError("Type arg is not valid, must be 'video' or 'voice'", new Exception());
                            }
                        } else {
                            showError("Args are invalid, usage: joinChannel <type> <chId>", new Exception());
                        }
                        break;
                    case "leaveChannel":
                        if (args.length > 1) {
                            // Not implemented
                        } else {
                            showError("Args are invalid, usage: leaveChannel <type> <chId>", new Exception());
                        }
                        break;
                }
            } catch (IOException e) {
                LOGGER.error("Error trying to start an AudioPlayer", e);
            }
            messageInput.clear();
        } else {
            sendMessage();
        }

    }

    /**
     * Send a message
     */
    private void sendMessage() {
        String content = messageInput.getText().trim();
        Message msg = client.generateMsg(content);

        try {
            client.sendMessage(msg);
            messageInput.clear();
        } catch (IOException e) {
            LOGGER.error(e);
            showError("Error sending message to the server: ", e);
            stop();
        }
    }

    private void appendMessageToUI(IMessage message) {
        Platform.runLater(() -> {
            LOGGER.info("Writing to UI");
            String timeStr = message.timestamp() != null
                    ? message.timestamp().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                    : LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));

            String formattedMessage = String.format("[%s] %s: %s",
                    timeStr,
                    message.username(),
                    message.content());
            chatList.getItems().add(formattedMessage);
            chatList.scrollTo(chatList.getItems().size() - 1);
        });
    }

    /**
     * Show an error alert
     */
    private void showError(String msg, Exception errorMessage) {
        Platform.runLater(() -> {
            if (!Platform.isFxApplicationThread()) {
                LOGGER.error(msg, errorMessage);
                return;
            }
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(msg);
            alert.setContentText(errorMessage.getMessage());
            alert.showAndWait();
        });
    }

    /**
     * Clean resources
     */
    @Override
    public void stop() {
        if (client != null) {
            client.disconnect();
        }
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
