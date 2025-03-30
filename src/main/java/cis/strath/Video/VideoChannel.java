package cis.strath.Video;

import cis.strath.Common.MultiChannel;
import cis.strath.Packet.ClientState;

import java.io.IOException;
import java.net.DatagramPacket;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

public class VideoChannel extends MultiChannel {
    private final LinkedBlockingQueue<byte[]> frameQueue = new LinkedBlockingQueue<>(5);
    private final CameraCapture cameraCapture = new CameraCapture();
    private final Thread cameraThread;
    private final Thread frameReceiver;
    private final VideoSink sink;
    private boolean running = true;

    static {
        org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.opencv_java.class);
    }

    public VideoChannel(String id, VideoSink sink, int port) {
        super(id, port);
        this.sink = sink;
        cameraCapture.onFrameCaptured(this::sendVideoData);
        cameraThread = new Thread(cameraCapture);
        frameReceiver = new Thread(this::receiveFrames);
    }

    public VideoChannel(String id, List<ClientState> clients, VideoSink sink, int port) {
        this(id, sink, port);
        extendChannelList(clients);
    }

    public void sendVideoData(byte[] data) {
        System.out.println("[VIDEO] Sending frames");
        this.sendVideoData(data);
    }

    @Override
    public void run() {
        cameraThread.start();
        frameReceiver.start();
    }

    private void receiveFrames() {
        byte[] buffer = new byte[65535];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

        System.out.println("[VIDEO] Packet from " + packet.getSocketAddress() + ", length: " + packet.getLength());

        while (running && !socket.isClosed()) {
            try {
                socket.receive(packet);
                byte[] actualData = new byte[packet.getLength()];
                System.arraycopy(packet.getData(), 0, actualData, 0, packet.getLength());
                frameQueue.offer(actualData);

                sink.showFrame(actualData);
            } catch (IOException e) {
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
