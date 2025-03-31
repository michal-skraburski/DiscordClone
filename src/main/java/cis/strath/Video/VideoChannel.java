package cis.strath.Video;

import cis.strath.Common.MultiChannel;
import cis.strath.Packet.ClientState;
import cis.strath.Video.VideoPreset;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class VideoChannel extends MultiChannel {
    private final static Logger LOGGER = LogManager.getLogger(VideoChannel.class);
    private final LinkedBlockingQueue<byte[]> frameQueue = new LinkedBlockingQueue<>(5);
    private final CameraCapture cameraCapture = new CameraCapture();
    private final Thread cameraThread;
    private final Thread frameReceiver;
    private final VideoSink sink;
    private boolean running = true;

    static {
        org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.opencv_java.class);
    }

    public VideoChannel(String id, VideoSink sink) {
        super(id);
        this.sink = sink;
        cameraCapture.onFrameCaptured(this::sendVideoData);
        cameraThread = new Thread(cameraCapture);
        frameReceiver = new Thread(this::receiveFrames);
    }

    public VideoChannel(String id, VideoSink sink, List<ClientState> clients) {
        this(id, sink);
        extendChannelList(clients);
    }

    public void sendVideoData(byte[] data) {
        LOGGER.debug("Sending frames");
        try {
            socket.send(new DatagramPacket(data, data.length, address));
        } catch (IOException e) {
            LOGGER.error("Failed to send video data", e);
        }
    }

    private static class FrameAssembler {
        private String currentFrameId;
        private byte[][] chunks;
        private int receivedChunks;
        private long lastChunkTime;
    }

    private final Map<String, FrameAssembler> frameAssemblers = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupExecutor = Executors.newSingleThreadScheduledExecutor();

    @Override
    public void run() {
        // Start cleanup thread for stale frames
        cleanupExecutor.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis();
            frameAssemblers.entrySet().removeIf(entry -> now - entry.getValue().lastChunkTime > 5000); // 5 second
                                                                                                       // timeout
        }, 1, 1, TimeUnit.MINUTES);
    }

    private void receiveFrames() {
        byte[] buffer = new byte[VideoPreset.MAX_UDP_SIZE];

        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

        while (running && !socket.isClosed()) {
            try {
                socket.receive(packet);
                byte[] packetData = Arrays.copyOf(packet.getData(), packet.getLength());

                // Parse header (first 10 bytes)
                String frameId = new String(packetData, 0, 8);
                int chunkNum = packetData[8] & 0xFF; // Convert byte to unsigned int
                int totalChunks = packetData[9] & 0xFF;

                // Get or create frame assembler
                FrameAssembler assembler = frameAssemblers.computeIfAbsent(frameId, k -> {
                    FrameAssembler fa = new FrameAssembler();
                    fa.currentFrameId = frameId;
                    fa.chunks = new byte[totalChunks][];
                    return fa;
                });

                // Store chunk (skip header bytes)
                assembler.chunks[chunkNum] = Arrays.copyOfRange(packetData, VideoPreset.HEADER_SIZE, packetData.length);
                assembler.receivedChunks++;
                assembler.lastChunkTime = System.currentTimeMillis();

                // Check if frame is complete
                if (assembler.receivedChunks == totalChunks) {
                    // Reassemble frame
                    ByteArrayOutputStream frameStream = new ByteArrayOutputStream();
                    for (byte[] chunk : assembler.chunks) {
                        frameStream.write(chunk, 0, chunk.length);
                    }

                    byte[] completeFrame = frameStream.toByteArray();
                    frameAssemblers.remove(frameId);

                    // Process complete frame
                    sink.showFrame(completeFrame);
                }

            } catch (IOException e) {
                LOGGER.error("Error receiving packet", e);
                running = false;
            }
        }
    }

    @Override
    public void close() {
        super.close();
        running = false;
        cameraCapture.stop();
    }
}
