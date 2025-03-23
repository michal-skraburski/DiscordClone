package cis.strath.Audio;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetSocketAddress;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.CapturePacket;
import cis.strath.Common.Channel;

public class AudioChannel extends Channel {
    private Logger LOGGER = LogManager.getLogger(AudioChannel.class);
    private AudioSink sink;
    protected ByteArrayInputStream bais;

    public AudioChannel(String id, InetSocketAddress address) {
        super(id, address);
        sink = AudioSink.getInstance();
        MicrophoneCapture microphoneCapture = new MicrophoneCapture();
        microphoneCapture.onAudioData(this::sendAudioData);
    }

    public void sendAudioData(byte[] data) {
        CapturePacket unwrappedPacket = new CapturePacket(data, id);
        byte[] wrappedPacket = unwrappedPacket.makePackage();
        DatagramPacket packet = new DatagramPacket(wrappedPacket, wrappedPacket.length, address);

        try {
            socket.send(packet);
        } catch (IOException e) {
            LOGGER.error("Failed to send audio data", e);
            socket.close();
        }
    }

    @Override
    public void onMessageReceived(Consumer<Channel> fn) {
        throw new UnsupportedOperationException("Unimplemented method 'onMessageReceived'");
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
