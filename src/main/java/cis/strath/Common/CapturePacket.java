package cis.strath.Common;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// encapsulates the audio data and the target channel id
// Remember the OSI model?
public class CapturePacket {
    private String targetChannelId;
    private byte[] packet;
    private static final Logger LOGGER = LogManager.getLogger(CapturePacket.class);

    public byte[] getPacket() {
        return packet;
    }

    public String getTargetChannelId() {
        return targetChannelId;
    }

    public CapturePacket(byte[] packet, String targetChannelId) {
        this.packet = packet;
        this.targetChannelId = targetChannelId;
    }

    private static CapturePacket unwrapPackage(byte[] wrappedPacket) {
        ByteArrayInputStream bais = new ByteArrayInputStream(wrappedPacket);
        DataInputStream dataInputStream = new DataInputStream(bais);

        String targetChannelId;
        byte[] packet;

        try {
            targetChannelId = dataInputStream.readUTF();
            int length = dataInputStream.readInt();

            packet = new byte[length];
            dataInputStream.readFully(packet);
        } catch (IOException e) {
            LOGGER.error("Error reading incoming byte data while unwrapping packet", e);
            return null;
        }

        return new CapturePacket(packet, targetChannelId);

    }

    public byte[] makePackage() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dataOutputStream = new DataOutputStream(baos);

        try {
            dataOutputStream.writeUTF(targetChannelId);
        } catch (IOException e) {
            LOGGER.error("Error writing targetChannelId into packet stream", e);
            return null;
        }

        try {
            dataOutputStream.writeInt(packet.length);
        } catch (IOException e) {
            LOGGER.error("Error writing packet length into packet stream", e);
            return null;
        }

        try {
            dataOutputStream.write(packet);
        } catch (IOException e) {
            LOGGER.error("Error writing byte array into packet stream", e);
            return null;
        }

        return baos.toByteArray();
    }
}
