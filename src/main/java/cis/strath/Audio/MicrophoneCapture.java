package cis.strath.Audio;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.function.Consumer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

class MicrophoneCapture implements Runnable {
    // Sample rate, 16-bit, mono, +/- PCM, little-endian
    private static final int SAMPLE_RATE = (int) AudioPreset.format.getSampleRate();
    private static final int FRAME_SIZE = 2; // 2 bytes for 16-bit mono
    private static final int CHUNK_SIZE = AudioPreset.CHUNK_SIZE; // Size of each audio packet to send
    private static final int BUFFER_SIZE = SAMPLE_RATE * FRAME_SIZE; // Total buffer size

    private AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
    private Logger LOGGER = LogManager.getLogger(MicrophoneCapture.class);
    private boolean running = false;
    private Consumer<byte[]> consumer;

    public void onAudioData(Consumer<byte[]> consumer) {
        this.consumer = consumer;
    }

    public void stop() {
        running = false;
    }

    @Override
    public void run() {
        LOGGER.info("Microphone capture started");
        running = true;

        if (!AudioSystem.isLineSupported(info)) {
            System.out.println("Line not supported");
            System.exit(0);
        }

        byte[] buffer = new byte[BUFFER_SIZE]; // Temporary high-capacity buffer
        TargetDataLine line;

        try {
            // Initialize the microphone line with the chosen format
            line = (TargetDataLine) AudioSystem.getLine(info);
            line.open(format);
            line.start();
        } catch (LineUnavailableException e) {
            e.printStackTrace();
            return;
        }

        LOGGER.info("Microphone line opened and started.");

        // Read data into a high-capacity buffer and split into chunks
        while (running) {
            int bytesRead = line.read(buffer, 0, BUFFER_SIZE);
            LOGGER.info("Read " + bytesRead + " bytes");

            if (bytesRead > 0) {
                // Send data in chunks
                int offset = 0;
                while (offset < bytesRead) {
                    int chunkLength = Math.min(CHUNK_SIZE, bytesRead - offset);
                    byte[] chunk = Arrays.copyOfRange(buffer, offset, offset + chunkLength);
                    consumer.accept(chunk); // Pass chunk to consumer (e.g., for transmission)
                    offset += chunkLength; // Move to the next chunk
                }
            }
        }

        line.stop();
        line.close();
    }
}
