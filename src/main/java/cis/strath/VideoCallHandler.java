package cis.strath;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import org.bytedeco.javacpp.Loader;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.videoio.VideoCapture;

import java.io.*;
import java.net.ConnectException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;

public class VideoCallHandler {

    private Stage stage;
    private ImageView localView;
    private StackPane localFeedContainer;
    private ImageView remoteView;
    private StackPane remoteFeedContainer;
    private final int sendPort;
    private final int receivePort;
    private final String remoteHost = "localhost";

    final int MAX_CHUNK_SIZE = 65507;

    private VideoCapture capture;
    static {
        // Trying to move this line out of here might be a waste of time
        // Important to note: Loading this class BEFORE JavaFX loads, will cause a
        // JavaFX library failure to load.
        // You can load it after that point, but before care to not load it after using
        // any org.opencv.* classes
        Loader.load(org.bytedeco.opencv.opencv_java.class);
    }

    /**
     * Creates a new stage and chooses the sendPort and receivePort
     */
    public VideoCallHandler() {
        if (canBindToPort(7001)) {
            sendPort = 7000;
            receivePort = 7001;
            System.out.println("sendPort=" + sendPort + ", receivePort=" + receivePort);
        } else {
            sendPort = 7001;
            receivePort = 7000;
            System.out.println("sendPort=" + sendPort + ", receivePort=" + receivePort);
        }

        stage = new Stage();
        localView = new ImageView();
        localView.setPreserveRatio(true);
        localView.setFitWidth(320);
        localFeedContainer = new StackPane();

        localFeedContainer.getChildren().add(new Label("Loading local feed..."));
        remoteView = new ImageView();
        remoteView.setPreserveRatio(true);
        remoteView.setFitWidth(320);
        remoteFeedContainer = new StackPane();
        remoteFeedContainer.getChildren().add(new Label("No remote feed"));

        VBox vbox = new VBox(10,
                new Label("Local Feed:"), localFeedContainer,
                new Label("Remote Feed:"), remoteFeedContainer);
        vbox.setStyle("-fx-padding: 10;");
        Scene scene = new Scene(vbox, 700, 600);
        stage.setScene(scene);
        stage.setTitle("P2P Video Call");
    }

    /**
     * Checks if the port is taken
     */
    private boolean canBindToPort(int port) {
        try (ServerSocket ss = new ServerSocket(port)) {
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * Starts the video call
     */
    public void startCall() {
        stage.show();
        new Thread(this::startSending).start();
        new Thread(this::startReceiving).start();
    }

    /**
     * Captures frames from the camera, encodes each as jpeg and sends to another
     * client
     */
    private void startSending() {
        capture = new VideoCapture(0);
        if (!capture.isOpened()) {
            Platform.runLater(() -> {
                localFeedContainer.getChildren().clear();
                localFeedContainer.getChildren().add(new Label("Webcam is not available"));
            });
            return;
        }

        Mat frame = new Mat();
        while (true) {
            try {
                Socket socket = new Socket(remoteHost, sendPort);
                OutputStream os = socket.getOutputStream();
                System.out.println("Connected to " + sendPort);
                while (true) {
                    if (!capture.read(frame) || frame.empty()) {
                        Platform.runLater(() -> {
                            localFeedContainer.getChildren().clear();
                            localFeedContainer.getChildren().add(new Label("Webcam is not available"));
                        });
                        break;
                    }

                    // Encode the frame into jpeg and send to another pear
                    MatOfByte mob = new MatOfByte();
                    Imgcodecs.imencode(".jpg", frame, mob);
                    byte[] frameBytes = mob.toArray();

                    // Split into chunks
                    int totalChunks = (int) Math.ceil(frameBytes.length / (double) MAX_CHUNK_SIZE);

                    // Send number of chunks
                    os.write(ByteBuffer.allocate(4).putInt(totalChunks).array());

                    for (int i = 0; i < totalChunks; i++) {
                        int start = i * MAX_CHUNK_SIZE;
                        int length = Math.min(MAX_CHUNK_SIZE, frameBytes.length - start);
                        byte[] chunk = new byte[length];
                        System.arraycopy(frameBytes, start, chunk, 0, length);

                        System.out.println("Sending chunk " + (i + 1) + "/" + totalChunks + ", size: " + length + " bytes");

                        os.write(ByteBuffer.allocate(4).putInt(length).array());
                        os.write(chunk);
                    }

                    System.out.println("Finished sending frame of total size: " + frameBytes.length + " bytes in " + totalChunks + " chunks");
                    os.flush();

//OLD
//                    // Send the size of the byte array first
//                    os.write(ByteBuffer.allocate(4).putInt(frameBytes.length).array());
//                    os.write(frameBytes);
//                    os.flush();

                    // Display the frame on UI
                    Image image = mat2Image(frame);
                    Platform.runLater(() -> {
                        if (!localFeedContainer.getChildren().contains(localView)) {
                            localFeedContainer.getChildren().clear();
                            localFeedContainer.getChildren().add(localView);
                        }
                        localView.setImage(image);
                    });

                    Thread.sleep(100); // 10 fps
                }

                socket.close();
                break;
            } catch (ConnectException ce) {
                System.err.println("Connection refused on port " + sendPort + ", retrying in 1 second...");
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    break;
                }
            } catch (Exception e) {
                e.printStackTrace();
                break;
            }
        }
        capture.release();
    }

    /**
     * Listens for incoming frames, decodes each frame and displays it on UI
     */
    private void startReceiving() {
        try (ServerSocket serverSocket = new ServerSocket(receivePort)) {
            System.out.println("Listening on port " + receivePort);
            Socket socket = serverSocket.accept();
            InputStream is = socket.getInputStream();

            while (true) {
                // Read the size of the byte array
                byte[] lengthBytes = new byte[4];
                int r = is.read(lengthBytes);
                if (r != 4)
                    break;
                int totalChunks = ByteBuffer.wrap(lengthBytes).getInt();


                ByteArrayOutputStream fullFrameBuffer = new ByteArrayOutputStream();
                for (int i = 0; i < totalChunks; i++) {
                    byte[] length = new byte[4];
                    if (is.read(length) != 4) break;
                    int chunkLength = ByteBuffer.wrap(length).getInt();

                    byte[] chunk = new byte[chunkLength];
                    int offset = 0;
                    while (offset < chunkLength) {
                        int count = is.read(chunk, offset, chunkLength - offset);
                        if (count == -1) break;
                        offset += count;
                    }

                    System.out.println("Received chunk " + (i + 1) + "/" + totalChunks + ", size: " + chunkLength + " bytes");

                    fullFrameBuffer.write(chunk);
                }

                // Read the byte array
                byte[] frameBytes = fullFrameBuffer.toByteArray();

                System.out.println("Reconstructed frame of size: " + frameBytes.length + " bytes");

                // Convert byte array to Mat and display it on UI
                Mat frame = Imgcodecs.imdecode(new MatOfByte(frameBytes), Imgcodecs.IMREAD_COLOR);
                if (frame != null && !frame.empty()) {
                    Image image = mat2Image(frame);
                    Platform.runLater(() -> {
                        if (!remoteFeedContainer.getChildren().contains(remoteView)) {
                            remoteFeedContainer.getChildren().clear();
                            remoteFeedContainer.getChildren().add(remoteView);
                        }
                        remoteView.setImage(image);
                    });
                }
            }
            socket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Converts opencv Mat to javaFX Image
     */
    private Image mat2Image(Mat frame) {
        MatOfByte mob = new MatOfByte();
        Imgcodecs.imencode(".jpg", frame, mob);
        return new Image(new ByteArrayInputStream(mob.toArray()));
    }
}
