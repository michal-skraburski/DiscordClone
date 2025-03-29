package cis.strath.Audio;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.MultiChannel;
import cis.strath.Packet.ClientState;

public class AudioChannel extends MultiChannel {
    private final static Logger LOGGER = LogManager.getLogger(AudioChannel.class);
    private final static AudioSink sink = AudioSink.getInstance();
    private final int CHUNK_SIZE = AudioPreset.CHUNK_SIZE;
    private final MicrophoneCapture microphoneCapture = new MicrophoneCapture();
    private final Thread microphoneThread = new Thread(microphoneCapture);
    private final BlockingQueue<byte[]> audioQueue = new LinkedBlockingQueue<>();
    private boolean running = false;

    public AudioChannel(String id) {
        super(id);
        microphoneCapture.onAudioData(this::sendAudioData);
        LOGGER.info("Audio channel started");
    }

    public AudioChannel(String id, List<ClientState> newChannels) {
        super(id, newChannels);
        microphoneCapture.onAudioData(this::sendAudioData);
        LOGGER.info("Audio channel started");
    }

    private void runAudioPlayer() {
        new Thread(() -> {
            while (running) {
                try {
                    byte[] data = audioQueue.take();
                    LOGGER.info("Processing audio packet");
                    processChunks(data);
                } catch (InterruptedException e) {
                    LOGGER.error("Failed to play audio", e);
                }
            }
        }).start();
    }

    @Override
    public void run() {
        running = true;
        microphoneThread.start();
        runAudioPlayer();
        LOGGER.info("Audio packet listening started");
        byte[] data = new byte[AudioPreset.CHUNK_SIZE];
        DatagramPacket packet = new DatagramPacket(data, data.length);
        while (!socket.isClosed() && running) {
            try {
                socket.receive(packet);
            } catch (IOException e) {
                close();
            }
            data = trimBuffer(packet.getData(), packet.getLength());
            LOGGER.warn("Got audio data of size {}, packet length {}", data.length, packet.getLength());
            try {
                audioQueue.put(data);
            } catch (InterruptedException e) {
                LOGGER.error("Interrupted: ", e);
                close();
            }
        }

        close();
    }

    public void sendAudioData(byte[] data) {
        this.broadcast(data);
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
        LOGGER.warn("LENGTH: {}", length);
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
    public void close() {
        super.close();
        this.microphoneCapture.stop();
        this.running = false;
    }

}
