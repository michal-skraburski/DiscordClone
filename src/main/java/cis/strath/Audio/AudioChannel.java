package cis.strath.Audio;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.Channel;

public class AudioChannel extends Channel {
    private static final Logger LOGGER = LogManager.getLogger(AudioChannel.class);
    private final AudioSink sink;
    private final int CHUNK_SIZE = AudioPreset.CHUNK_SIZE;
    private final BlockingQueue<byte[]> packetQueue = new LinkedBlockingQueue<>();

    public AudioChannel() {
        super();
        sink = AudioSink.getInstance();
        try {
            // this.socket.setReceiveBufferSize(32768);
            this.socket.setReuseAddress(true);
        } catch (SocketException e) {
            throw new RuntimeException(e);
        }

    }

    // public AudioChannel(String id, InetSocketAddress address) {
    // super(id, address);
    // sink = AudioSink.getInstance();
    // this.start();
    // }

    public void start() {
        MicrophoneCapture microphoneCapture = new MicrophoneCapture();
        microphoneCapture.onAudioData(this::sendAudioData);
        LOGGER.info("Audio channel started");
        new Thread(microphoneCapture).start();
        new Thread(() -> onMessageReceived(null)).start();
        new Thread(() -> {
            try {
                while (true) {
                    byte[] data = packetQueue.take();
                    long time = System.nanoTime();
                    processChunks(data);
                    long newTime = System.nanoTime();
                    // LOGGER.warn("Time taken: " + (newTime - time));
                    // LOGGER.warn("Time taken: " + (long) ((0.36) - ((newTime - time) / 1e+6)));
                    // Thread.sleep((long) (0.36), (int) (newTime - time));
                    // LOGGER.warn("Time taken: {} ", newTime - time);
                    // LOGGER.warn("Processed audio packet of size {}", data.length);
                    // LOGGER.warn("Pakcet queue size: {}", packetQueue.size());

                }
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }).start();
    }

    public void sendAudioData(byte[] data) {
        DatagramPacket packet = new DatagramPacket(data, data.length, address);

        try {
            LOGGER.info("Sending audio packet to " + address);
            socket.send(packet);
        } catch (IOException e) {
            LOGGER.error("Failed to send audio data", e);
            socket.close();
        }
    }

    @Override
    public void onMessageReceived(Consumer<Channel> fn) {
        if (socket == null || socket.isClosed()) {
            return;
        }
        try {
            byte[] buffer = new byte[CHUNK_SIZE]; // Use a smaller buffer for chunking
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            LOGGER.info("Listening for audio packet on address " + socket.getLocalSocketAddress());

            while (true) {
                socket.receive(packet);
                LOGGER.info("Received audio packet of size {}", packet.getLength());

                // Only handle the part of the data that was actually received
                byte[] audioData = trimBuffer(packet.getData(), packet.getLength());
                processChunks(audioData);
                // packetQueue.add(audioData);
            }
        } catch (IOException e) {
            LOGGER.error("Error in AudioChannel onMessageReceived method", e);
        }
    }

    /**
     * Trims the buffer to the actual size of the received data.
     *
     * @param data   The full buffer array
     * @param length The actual length of data received
     * @return A byte array with only the valid part of the buffer
     */
    private byte[] trimBuffer(byte[] data, int length) {
        if (length == data.length) {
            return data; // No trimming needed if length matches buffer size
        }
        byte[] trimmedData = new byte[length];
        System.arraycopy(data, 0, trimmedData, 0, length);
        return trimmedData;
    }

    /**
     * Processes the received data in smaller chunks.
     *
     * @param data The raw audio data received in the packet
     */
    private void processChunks(byte[] data) {
        int chunkSize = CHUNK_SIZE; // Define the desired chunk size
        int offset = 0;

        while (offset < data.length) {
            int bytesToProcess = Math.min(chunkSize, data.length - offset);
            byte[] chunk = new byte[bytesToProcess];
            System.arraycopy(data, offset, chunk, 0, bytesToProcess);

            // Pass the chunk to the sink for playing or further handling
            LOGGER.info("Processing audio chunk of size {}", chunk.length);
            sink.playAudio(chunk);
            offset += bytesToProcess;
        }
    }

    @Override
    public void onMessageSent(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onMessageSent'");
    }

    @Override
    public void onMessageError(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onMessageError'");
    }

    @Override
    public void onChannelError(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onChannelError'");
    }

    @Override
    public void onChannelClose(Runnable fn) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'onChannelClose'");
    }

}
