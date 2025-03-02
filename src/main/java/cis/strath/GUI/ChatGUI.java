package cis.strath.GUI;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ChatGUI extends Application {

    private String clientName;
    private ListView<String> chatList;
    private TextField messageInput;
    private Socket socket;
    private BufferedReader reader;
    private BufferedWriter writer;

    private static final InetSocketAddress SOCKET_ADDRESS = new InetSocketAddress("localhost", 12935);

    @Override
    public void start(Stage primaryStage) {
        // Generate a default name
        String defaultName = "Anonymous" + ((int) (Math.random() * 1000));
        TextInputDialog nameDialog = new TextInputDialog(defaultName);
        nameDialog.setTitle("Chat Name");
        nameDialog.setHeaderText("Enter your chat name:");
        Optional<String> result = nameDialog.showAndWait();
        clientName = result.orElse(defaultName).trim();
        if (clientName.isEmpty()) {
            clientName = defaultName;
        }

        // Set up GUI
        chatList = new ListView<>();
        messageInput = new TextField();
        messageInput.setPromptText("Enter your message here...");

        HBox.setHgrow(messageInput, Priority.ALWAYS);
        messageInput.setOnAction(e -> sendMessage());

        Button sendButton = new Button("Send");
        sendButton.setOnAction(e -> sendMessage());

        HBox bottomBox = new HBox(5, messageInput, sendButton);
        BorderPane root = new BorderPane();
        root.setCenter(chatList);
        root.setBottom(bottomBox);
        Scene scene = new Scene(root, 600, 400);
        primaryStage.setTitle("ChatGUI - " + clientName);
        primaryStage.setScene(scene);
        primaryStage.show();

        // Connect to the server
        initializeConnection();
    }

    /**
     * Create a client socket
     */
    private Socket makeSocket() throws IOException {
        return new Socket("localhost", SOCKET_ADDRESS.getPort());
    }

    /**
     * Connect to the server
     */
    private void initializeConnection() {
        new Thread(() -> {
            try {
                socket = makeSocket();
                setupStreams();
                Platform.runLater(() ->
                        chatList.getItems().add("Connected to server: " + socket.getRemoteSocketAddress())
                );
                listenForMessages();
            } catch (IOException e) {
                Platform.runLater(() -> showError("Error initializing connection: " + e.getMessage()));
            }
        }).start();
    }

    /**
     * Create a reader and writer for the socket
     */
    private void setupStreams() throws IOException {
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    /**
     * Send a message
     */
    private void sendMessage() {
        String message = messageInput.getText().trim();
        if (message.isEmpty()) {
            return;
        }
        // Format the message first and add a timestamp
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String formattedMessage = clientName + " [" + time + "]: " + message;

        chatList.getItems().add(formattedMessage);
        messageInput.clear();

        try {
            writer.write(formattedMessage + "\n");
            writer.flush();
        } catch (IOException e) {
            showError("Error sending message: " + e.getMessage());
        }
    }

    /**
     * Listen for messages and update the chat
     */
    private void listenForMessages() {
        new Thread(() -> {
            try {
                String msg;
                while ((msg = reader.readLine()) != null) {
                    String incomingMessage = msg.trim(); //trims whitespace

                    if(!incomingMessage.isEmpty()){
                        Platform.runLater(() -> chatList.getItems().add(incomingMessage));
                    }
                }
            } catch (IOException e) {
                Platform.runLater(() -> showError("Connection lost: " + e.getMessage()));
            }
        }).start();
    }

    /**
     * Show an error alert
     */
    private void showError(String errorMessage) {
        Alert alert = new Alert(Alert.AlertType.ERROR, errorMessage, ButtonType.OK);
        alert.showAndWait();
    }

    /**
     * Clean resources
     */
    @Override
    public void stop() throws Exception {
        try {
            if (socket != null) socket.close();
            if (reader != null) reader.close();
            if (writer != null) writer.close();
        } catch (IOException e) {

        }
        super.stop();
    }

    public static void main(String[] args) {

        launch(args);
    }
}
