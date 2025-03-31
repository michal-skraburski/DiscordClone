package cis.strath.Video;

public class VideoPreset {
    public static final int MAX_UDP_SIZE = 65507; // Safe UDP payload size
    public static final int HEADER_SIZE = 10; // For frame ID + chunk info
    public static final int CHUNK_SIZE = MAX_UDP_SIZE - HEADER_SIZE;
}
