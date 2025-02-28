package cis.strath;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.GUI.ChatGUI;

public class NIOFactory { // Not really a factory
    private static InetSocketAddress socketAddress = new InetSocketAddress("localhost", 12935);
    private static boolean isServerBound = isServerBound(NIOFactory.socketAddress);
    private static Logger LOGGER = LogManager.getLogger(NIOFactory.class);

    private static boolean isServerBound(InetSocketAddress socketAddress) {
        Socket socket;
        try {
            socket = new Socket(socketAddress.getAddress(), socketAddress.getPort());
            socket.close();
            return true;
        } catch (IOException e) {
        }

        return false;
    }

    public static void main(String[] args) {
        if (!isServerBound) {
            new NIOServer();
        } else {
            new ChatGUI();
        }
    }
}
