package cis.strath.GUI;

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
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ChatGUI extends Application {

    private GUIBackend client;
    private ListView<IMessage> chatList;
    private TextField messageInput;
    private Window window;

    private static final java.util.concurrent.ConcurrentHashMap<FileMessage, Node> previewCache = new java.util.concurrent.ConcurrentHashMap<>();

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

        HBox.setHgrow(messageInput, Priority.ALWAYS);
        messageInput.setOnAction(e -> sendMessage());

        Button sendButton = new Button("Send");
        sendButton.setOnAction(e -> sendMessage());

        Button sendFileButton = new Button("Send File");
        sendFileButton.setOnAction(e -> sendFile());

        Button videoCallButton = new Button("Start Video Call");
        videoCallButton.setOnAction(e -> {
            VideoCallHandler vcw = new VideoCallHandler();
            vcw.startCall();
        });

        HBox bottomBox = new HBox(5, messageInput, sendButton, sendFileButton, videoCallButton);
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
        if (content.isEmpty())
            return;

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
