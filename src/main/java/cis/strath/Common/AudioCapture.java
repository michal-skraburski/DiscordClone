package cis.strath.Common;

import java.net.DatagramPacket;

// encapsulates the audio data and the target channel id
public class AudioCapture {
    private DatagramPacket packet;

    public DatagramPacket getPacket() {
        return packet;
    }

    public String getSeralizedTargetChannelId() {
        return seralizedTargetChannelId;
    }

    private String seralizedTargetChannelId;

    public AudioCapture(String target, DatagramPacket packet) {
        this.seralizedTargetChannelId = target;
        this.packet = packet;
    }
}
