package cis.strath.GUI;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.*;
import cis.strath.Interface.IMessage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ChatGUI extends Application {

    private GUIBackend client;
    private ListView<IMessage> chatList;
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
        chatList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(IMessage item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else if (item instanceof FileMessage fileMsg) {
                    String header = fileMsg.identity().username() + " [" +
                            fileMsg.timestamp().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "]: sent file ";
                    Label headerLabel = new Label(header);
                    Hyperlink fileLink = new Hyperlink(fileMsg.fileName());
                    fileLink.setOnAction(e -> {
                        // Open a save dialog for downloading the file.
                        FileChooser fileChooser = new FileChooser();
                        fileChooser.setTitle("Save File");
                        fileChooser.setInitialFileName(fileMsg.fileName());
                        File saveFile = fileChooser.showSaveDialog(getScene().getWindow());
                        if (saveFile != null) {
                            try (FileOutputStream fos = new FileOutputStream(saveFile)) {
                                fos.write(fileMsg.fileData());
                            } catch (IOException ex) {
                                LOGGER.error("Error saving file: ", ex);
                                Alert alert = new Alert(Alert.AlertType.ERROR, "Error saving file: " + ex.getMessage(), ButtonType.OK);
                                alert.showAndWait();
                            }
                        }
                    });
                    Label footerLabel = new Label(" (" + fileMsg.fileData().length + " bytes)");
                    HBox hbox = new HBox(5, headerLabel, fileLink, footerLabel);
                    setGraphic(hbox);
                    setText(null);
                } else {
                    setText(item.toString());
                    setGraphic(null);
                }
            }
        });

        messageInput = new TextField();
        messageInput.setPromptText("Enter your message here...");

        HBox.setHgrow(messageInput, Priority.ALWAYS);
        messageInput.setOnAction(e -> sendMessage());

        Button sendButton = new Button("Send");
        sendButton.setOnAction(e -> sendMessage());

        Button sendFileButton = new Button("Send File");
        sendFileButton.setOnAction(e -> sendFile());

        HBox bottomBox = new HBox(5, messageInput, sendButton, sendFileButton);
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

    /**
     * Send a file message.
     */
    private void sendFile() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select File to Send");
        File file = fileChooser.showOpenDialog(window);
        if (file != null) {
            try {
                byte[] fileData = Files.readAllBytes(file.toPath());

                FileMessage fileMessage = new FileMessage(client.getIdentity(), file.getName(), fileData);
                client.sendMessage(fileMessage);
                appendMessageToUI(fileMessage);
            } catch (IOException e) {
                LOGGER.error(e);
                showError("Error sending file: ", e);
            }
        }
    }

    private void appendMessageToUI(IMessage message) {
        Platform.runLater(() -> {
            chatList.getItems().add(message);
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
