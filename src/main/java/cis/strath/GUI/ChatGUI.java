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
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ChatGUI extends Application {

    private GUIBackend client;
    private ListView<String> chatList;
    private TextField messageInput;
    private Window window;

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
        BorderPane root = new BorderPane();
        root.setCenter(chatList);
        root.setBottom(bottomBox);
        Scene scene = new Scene(root, 600, 400);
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

        try {
            this.client = new GUIBackend(SOCKET_ADDRESS, new Identity(clientName));
            this.client.listenForMessages((IMessage msg) -> appendMessageToUI(msg),
                    (String msg, Exception e) -> showError(msg, e));
        } catch (IOException e) {
            LOGGER.error(e);
            showError("Error connecting to the server: ", e);
            stop();
        }

        primaryStage.show();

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
                        client.createAudioPlayer();
                        break;
                    case "joinChannel":
                        if (args.length > 1) {
                            LOGGER.info("Joining channel: ", args[1]);
                            client.createAudioPlayer(args[1]);
                        } else {
                            showError("No id passed", new Exception());
                        }
                        break;
                }
            } catch (IOException e) {
                LOGGER.error("Error trying to start an AudioPlayer", e);
            }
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
        } catch (IOException e) {
            LOGGER.error(e);
            showError("Error sending message to the server: ", e);
            stop();
        }
        messageInput.clear();
        appendMessageToUI(msg);
    }

    private void appendMessageToUI(IMessage message) {
        Platform.runLater(() -> {
            chatList.getItems().add(message.toString());
        });
    }

    /**
     * Show an error alert
     */
    private void showError(String msg, Exception errorMessage) {
        LOGGER.error(errorMessage);
        if (window != null) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR, msg + errorMessage.getMessage(), ButtonType.OK);
                alert.showAndWait();
                if (!client.isRunning())
                    this.stop();
            });
        }

    }

    /**
     * Clean resources
     */
    @Override
    public void stop() {
        if (client.isRunning())
            client.stop();
        try {
            super.stop();
        } catch (Exception e) {
            LOGGER.error(e);
        }
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
