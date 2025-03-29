package cis.strath.Audio;

import javax.sound.sampled.AudioFormat;

public interface AudioPreset {
    public final static AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
    public final static int CHUNK_SIZE = 1764; // 100ms

}
