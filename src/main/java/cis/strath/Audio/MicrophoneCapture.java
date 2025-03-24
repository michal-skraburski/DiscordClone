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
    AudioFormat format = new AudioFormat(22050, 16, 1, true, false);
    DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
    Logger LOGGER = LogManager.getLogger(MicrophoneCapture.class);
    Consumer<byte[]> consumer;

    public void onAudioData(Consumer<byte[]> consumer) {
        this.consumer = consumer;
    }

    @Override
    public void run() {
        LOGGER.info("Microphone capture started");
        if (!AudioSystem.isLineSupported(info)) {
            System.out.println("Line not supported");
            System.exit(0);
            // TODO: throw exception
        }

        int bufferSize = (int) format.getSampleRate() * format.getFrameSize();
        byte[] buffer = new byte[bufferSize];

        TargetDataLine line;

        try {
            line = (TargetDataLine) AudioSystem.getLine(info);
            line.open(format);
            line.start();
        } catch (LineUnavailableException e) {
            e.printStackTrace();
            return;
        }

        int bytesRead = 0;
        while ((bytesRead = line.read(buffer, 0, buffer.length)) != -1) {
            LOGGER.info("Read " + bytesRead + " bytes");
            consumer.accept(Arrays.copyOf(buffer, bytesRead));
        }

        line.stop();
        line.close();

    }

}
