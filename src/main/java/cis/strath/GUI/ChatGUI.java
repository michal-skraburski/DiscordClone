package cis.strath.GUI;

import cis.strath.Common.ChannelMessage;
import cis.strath.Common.FileMessage;
import cis.strath.Common.Identity;
import cis.strath.Common.Message;
import cis.strath.Interface.IMessage;
import cis.strath.VideoCallHandler;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bytedeco.javacpp.Loader;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ChatGUI extends Application {

    private GUIBackend client;
    private ListView<IMessage> chatList;
    private TextField messageInput;
    private Window window;
    private WhiteboardCanvas whiteboard;

    private static final java.util.concurrent.ConcurrentHashMap<FileMessage, Node> previewCache = new java.util.concurrent.ConcurrentHashMap<>();

    private static InetSocketAddress SOCKET_ADDRESS;
    private static final Logger LOGGER = LogManager.getLogger(ChatGUI.class);

    @Override
    public void start(Stage primaryStage) {

        TextInputDialog ipDialog = new TextInputDialog("192.168.0.");
        String ipAddr;
        while (true) {
            ipDialog.setTitle("Server IP Address");
            ipDialog.setHeaderText("Enter the IP address of the server:");
            Optional<String> ipRes = ipDialog.showAndWait();
            ipAddr = ipRes.orElseThrow();
            if (isValidIpWithPort(ipAddr)) {
                break;
            }
        }
        SOCKET_ADDRESS = parseAddress(ipAddr);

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
                    ///// FILE MESSAGE /////

                    // Create a message
                    String headerText = fileMsg.identity().username() + " [" +
                            fileMsg.timestamp().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "]: sent a file ";
                    Label headerLabel = new Label(headerText);

                    Hyperlink downloadLink = new Hyperlink(fileMsg.fileName());
                    downloadLink.setOnAction(e -> {
                        FileChooser fileChooser = new FileChooser();
                        fileChooser.setTitle("Save File");
                        fileChooser.setInitialFileName(fileMsg.fileName());
                        File saveFile = fileChooser.showSaveDialog(getScene().getWindow());
                        if (saveFile != null) {
                            try (FileOutputStream fos = new FileOutputStream(saveFile)) {
                                fos.write(fileMsg.fileData());
                            } catch (IOException ex) {
                                ex.printStackTrace();
                            }
                        }
                    });
                    Label sizeLabel = new Label(" (" + fileMsg.fileData().length + " bytes)");
                    HBox headerBox = new HBox(5, headerLabel, downloadLink, sizeLabel);

                    // Create a preview
                    Node previewNode = null;
                    String lowerName = fileMsg.fileName().toLowerCase();
                    if (lowerName.endsWith(".png") || lowerName.endsWith(".jpg") ||
                            lowerName.endsWith(".jpeg") || lowerName.endsWith(".gif")) {
                        // IMAGE
                        ByteArrayInputStream bis = new ByteArrayInputStream(fileMsg.fileData());
                        Image image = new Image(bis);
                        ImageView thumbnail = new ImageView(image);
                        thumbnail.setFitWidth(200);
                        thumbnail.setPreserveRatio(true);

                        thumbnail.setOnMouseClicked(e -> {
                            Stage stage = new Stage();
                            ImageView largeView = new ImageView(image);
                            largeView.setPreserveRatio(true);
                            double naturalWidth = image.getWidth();
                            double naturalHeight = image.getHeight();

                            double screenWidth = Screen.getPrimary().getVisualBounds().getWidth();
                            double screenHeight = Screen.getPrimary().getVisualBounds().getHeight();
                            // Open in default resolution or scale it if it's too big
                            double scale = Math.min(1.0,
                                    Math.min(screenWidth / naturalWidth, screenHeight / naturalHeight));
                            largeView.setFitWidth(naturalWidth * scale);
                            largeView.setFitHeight(naturalHeight * scale);
                            Scene scene = new Scene(new BorderPane(largeView));
                            stage.setScene(scene);
                            stage.setTitle(fileMsg.fileName());
                            stage.show();
                        });
                        previewNode = thumbnail;
                    } else if (lowerName.endsWith(".mp4") || lowerName.endsWith(".avi") || lowerName.endsWith(".mov")) {
                        // VIDEO
                        previewNode = previewCache.get(fileMsg);
                        if (previewNode == null) {
                            try {
                                // Create a temp file for the video data
                                File tempFile = File.createTempFile("video_thumb_", "_" + fileMsg.fileName());
                                tempFile.deleteOnExit();
                                try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                                    fos.write(fileMsg.fileData());
                                }
                                Media media = new Media(tempFile.toURI().toString());
                                MediaPlayer mediaPlayer = new MediaPlayer(media);
                                MediaView mediaView = new MediaView(mediaPlayer);
                                mediaView.setFitWidth(200);
                                mediaView.setPreserveRatio(true);
                                // Seek a frame for the thumbnail
                                mediaPlayer.setOnReady(() -> {
                                    mediaPlayer.seek(javafx.util.Duration.seconds(1));
                                    mediaPlayer.pause();
                                });
                                // When clicked, open a larger media player
                                mediaView.setOnMouseClicked(e -> {
                                    Stage stage = new Stage();
                                    MediaPlayer largeMediaPlayer = new MediaPlayer(media);
                                    MediaView largeMediaView = new MediaView(largeMediaPlayer);
                                    largeMediaView.setPreserveRatio(true);
                                    BorderPane videoPane = new BorderPane(largeMediaView);
                                    Scene scene = new Scene(videoPane);
                                    stage.setScene(scene);
                                    stage.setTitle(fileMsg.fileName());

                                    largeMediaPlayer.setOnReady(() -> {
                                        double videoWidth = media.getWidth();
                                        double videoHeight = media.getHeight();
                                        double screenWidth = Screen.getPrimary().getVisualBounds().getWidth() * 0.9;
                                        double screenHeight = Screen.getPrimary().getVisualBounds().getHeight() * 0.9;
                                        double scale = Math.min(1.0,
                                                Math.min(screenWidth / videoWidth, screenHeight / videoHeight));
                                        double newWidth = videoWidth * scale;
                                        double newHeight = videoHeight * scale;
                                        largeMediaView.setFitWidth(newWidth);
                                        largeMediaView.setFitHeight(newHeight);
                                        stage.sizeToScene();
                                        stage.centerOnScreen();
                                    });
                                    stage.show();
                                    largeMediaPlayer.play();
                                });
                                previewNode = mediaView;
                                previewCache.put(fileMsg, previewNode);
                            } catch (IOException ex) {
                                ex.printStackTrace();
                                previewNode = new Label("Video preview not available.");
                            }
                        }
                    }
                    VBox vbox = new VBox(5, headerBox);
                    if (previewNode != null) {
                        vbox.getChildren().add(previewNode);
                    }
                    setGraphic(vbox);
                    setText(null);
                } else {
                    // TEXT MESSAGE
                    setText(item.toString());
                    setGraphic(null);
                }
            }
        });

        messageInput = new TextField();
        messageInput.setPromptText("Enter your message here...");

        Button sendFileButton = new Button("Send File");
        sendFileButton.setOnAction(e -> sendFile());

        Button videoCallButton = new Button("Start Video Call");
        videoCallButton.setOnAction(e -> {
            VideoCallHandler vcw = new VideoCallHandler();
            vcw.startCall();
        });
        Button sendButton = new Button("Send");
        sendButton.setOnAction(e -> handleUserSend());

        HBox bottomBox = new HBox(5, messageInput, sendButton, sendFileButton, videoCallButton);
        BorderPane root = new BorderPane();
        SplitPane splitPane = new SplitPane();
        splitPane.setDividerPositions(0.3); // 30% for chat, 70% for whiteboard
        root.setCenter(splitPane);
        HBox.setHgrow(messageInput, Priority.ALWAYS);
        messageInput.setOnAction(e -> handleUserSend());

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

    private boolean isValidIpWithPort(String input) {
        String regex = "^((25[0-5]|2[0-4][0-9]|[0-1]?[0-9][0-9]?)\\.){3}" +
                "(25[0-5]|2[0-4][0-9]|[0-1]?[0-9][0-9]?):" +
                "(6553[0-5]|655[0-2][0-9]|65[0-4][0-9]{2}|6[0-4][0-9]{3}|[1-5][0-9]{4}|[0-9]{1,4})$";
        return input.matches(regex);
    }

    private InetSocketAddress parseAddress(String validAddr) {
        // Split into IP and port
        String[] parts = validAddr.split(":");
        String ip = parts[0];
        int port = Integer.parseInt(parts[1]);

        // Create and return InetSocketAddress
        return new InetSocketAddress(ip, port);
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
        if (content.isEmpty())
            return;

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

    /**
     * Send a file message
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
                //appendMessageToUI(fileMessage);
            } catch (IOException e) {
                LOGGER.error(e);
                showError("Error sending file: ", e);
            }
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
            chatList.getItems().add(message);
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
