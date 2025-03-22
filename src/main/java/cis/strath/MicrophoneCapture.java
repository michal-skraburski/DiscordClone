package cis.strath;

import java.io.ByteArrayOutputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

class MicrophoneCapture implements Runnable {
    // Sample rate, 16-bit, stereo, +/- PCM, little-endian
    AudioFormat format = new AudioFormat(44100, 16, 2, true, false);
    ByteArrayOutputStream baos = null;
    DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
    Logger LOGGER = LogManager.getLogger(MicrophoneCapture.class);

    public MicrophoneCapture(ByteArrayOutputStream baos) {
        this.baos = baos;
    }

    @Override
    public void run() {
        if (!AudioSystem.isLineSupported(info)) {
            System.out.println("Line not supported");
            System.exit(0);
            // TODO: throw exception
        }

        if (baos == null) {
            System.out.println("Byte array output stream not initialized");
            System.exit(0);
            // TODO: throw exception
        }

        int bufferSize = (int) format.getSampleRate() * format.getFrameSize();
        byte[] buffer = new byte[bufferSize];

        TargetDataLine line;

        try {
            line = (TargetDataLine) AudioSystem.getLine(info);
        } catch (LineUnavailableException e) {
            e.printStackTrace();
            return;
        }

        int bytesRead = 0;
        while ((bytesRead = line.read(buffer, 0, buffer.length)) != -1) {
            baos.write(buffer, 0, bytesRead);
        }

        line.stop();
        line.close();
        try {
            baos.close();
        } catch (Exception e) {
            LOGGER.error("Error closing byte array output stream");
        }

    }

}
