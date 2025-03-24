package cis.strath.Common;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// encapsulates the audio data and the target channel id
// Remember the OSI model?
public class CapturePacket {
    private String targetChannelId;
    private byte[] packet;
    private int packetLength;
    private static final Logger LOGGER = LogManager.getLogger(CapturePacket.class);

    public byte[] getPacket() {
        return packet;
    }

    public String getTargetChannelId() {
        return targetChannelId;
    }

    public CapturePacket(byte[] packet, String targetChannelId) {
        this.packet = packet;
        this.packetLength = packet.length;
        this.targetChannelId = targetChannelId;
    }

    public static CapturePacket unwrapPackage(byte[] wrappedPacket) {
        ByteArrayInputStream bais = new ByteArrayInputStream(wrappedPacket);
        DataInputStream dataInputStream = new DataInputStream(bais);

        String targetChannelId;
        byte[] packet;

        try {
            targetChannelId = dataInputStream.readUTF();
            LOGGER.info("Target channel id is {}, with length {} ", targetChannelId, targetChannelId.getBytes().length);
            int length = dataInputStream.readInt();
            LOGGER.info("Packet length is {}", length);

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
        LOGGER.info("DOS size: {}", dataOutputStream.size());

        try {
            dataOutputStream.writeUTF(targetChannelId);
            LOGGER.info("DOS size: {}", dataOutputStream.size());
        } catch (IOException e) {
            LOGGER.error("Error writing targetChannelId into packet stream", e);
            return null;
        }

        try {
            LOGGER.info("Writing packet length {}", packet.length);
            dataOutputStream.writeInt(packet.length);
            LOGGER.info("DOS size: {}", dataOutputStream.size());
        } catch (IOException e) {
            LOGGER.error("Error writing packet length into packet stream", e);
            return null;
        }

        try {
            dataOutputStream.write(packet);
            LOGGER.info("DOS size: {}", dataOutputStream.size());
        } catch (IOException e) {
            LOGGER.error("Error writing byte array into packet stream", e);
            return null;
        }

        return baos.toByteArray();
    }
}
