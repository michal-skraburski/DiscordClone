package cis.strath.Video;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bytedeco.javacpp.Loader;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.function.Consumer;

public class CameraCapture implements Runnable {
    private final static Logger LOGGER = LogManager.getLogger(CameraCapture.class);
    private final VideoCapture capture = new VideoCapture(0);
    private volatile boolean running = true;
    private VideoSink localPlayback;
    private Consumer<byte[]> onFrame;
    private int byteSizePerFrame;

    public int getByteSizePerFrame() {
        return byteSizePerFrame;
    }

    public CameraCapture(VideoSink localPlayback) {
        this.localPlayback = localPlayback;
        capture.open(0);

        Mat frame = new Mat();
        capture.set(Videoio.CAP_PROP_FRAME_WIDTH, 640);
        capture.set(Videoio.CAP_PROP_FRAME_HEIGHT, 480);
        capture.read(frame);
        byteSizePerFrame = (int) (frame.total() * frame.elemSize());
    }

    public void onFrameCaptured(Consumer<byte[]> callback) {
        this.onFrame = callback;
    }

    public void stop() {
        running = false;
    }

    private static final int MAX_UDP_SIZE = 65507; // Safe UDP payload size
    private static final int HEADER_SIZE = 10; // For frame ID + chunk info
    private static final int CHUNK_SIZE = MAX_UDP_SIZE - HEADER_SIZE;

    private void sendFrame(byte[] frameData) {
        // Generate unique frame ID
        String frameId = UUID.randomUUID().toString().substring(0, 8);
        int totalChunks = (int) Math.ceil(frameData.length / (double) CHUNK_SIZE);

        for (int chunkNum = 0; chunkNum < totalChunks; chunkNum++) {
            int offset = chunkNum * CHUNK_SIZE;
            int chunkLength = Math.min(CHUNK_SIZE, frameData.length - offset);

            // Create chunk with header
            ByteArrayOutputStream chunkStream = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(chunkStream);

            try {
                // Write header (frameId:8 bytes, chunkNum:1 byte, totalChunks:1 byte)
                dos.writeBytes(frameId);
                dos.writeByte(chunkNum);
                dos.writeByte(totalChunks);

                // Write chunk data
                dos.write(frameData, offset, chunkLength);

                // Send packet
                byte[] packetData = chunkStream.toByteArray();
                onFrame.accept(packetData);
                LOGGER.debug("Chunk sent: " + frameId + " (" + chunkNum + "/" + totalChunks + ")");

            } catch (IOException e) {
                LOGGER.error("Error sending chunk", e);
            }
        }
    }

    @Override
    public void run() {
        if (!capture.isOpened()) {
            return;
        }
        Mat frame = new Mat();

        while (running) {
            if (capture.read(frame) && !frame.empty()) {
                MatOfByte buffer = new MatOfByte();
                Imgcodecs.imencode(".jpg", frame, buffer);
                byte[] data = buffer.toArray();

                localPlayback.showFrame(data);
                sendFrame(data);

                try {
                    Thread.sleep(100); // ~10fps
                } catch (InterruptedException ignored) {
                }
            }
        }

        capture.release();
    }
}
