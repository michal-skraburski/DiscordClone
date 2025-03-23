package cis.strath.Audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AudioSink {
    private Logger LOGGER = LogManager.getLogger(AudioSink.class);
    private static volatile AudioSink instance;
    private SourceDataLine sourceDataLine;

    // Sample rate, 16-bit, stereo, +/- PCM, little-endian
    AudioFormat format = new AudioFormat(44100, 16, 2, true, false);

    private AudioSink() {
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        try {
            sourceDataLine = (SourceDataLine) AudioSystem.getLine(info);
            sourceDataLine.open(format);
        } catch (LineUnavailableException e) {
            LOGGER.error("Failed to open audio line", e);
        }
        sourceDataLine.start();
    }

    public static AudioSink getInstance() {
        if (instance == null) {
            synchronized (AudioSink.class) {
                if (instance == null) {
                    instance = new AudioSink();
                }
            }
        }
        return instance;
    }

    public void playAudio(byte[] data) {
        if (sourceDataLine == null) {
            LOGGER.error("Audio line is not open");
            return;
        }
        sourceDataLine.write(data, 0, data.length);
    }

    public void close() {
        if (sourceDataLine == null) {
            return;
        }
        sourceDataLine.drain();
        sourceDataLine.close();
        sourceDataLine = null;
    }
}
