package cis.strath;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ClientServerPair {

    private static final Logger LOGGER = LogManager.getLogger(ClientServerPair.class);
    Socket s;
    static ServerSocket serverSocket;
    static InetSocketAddress socketAddress = new InetSocketAddress("localhost", 12935);

    private static Socket makeSocket() throws IOException {
        return new Socket("localhost", socketAddress.getPort());
    }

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

    private static void startServer() {
        try {
            ServerSocket newServerSocket = new ServerSocket(socketAddress.getPort());
            serverSocket = newServerSocket;
            LOGGER.info("Server started on port " + socketAddress.getPort());
        } catch (IOException e) {

            e.printStackTrace();
        }
        return;
    }

    public ClientServerPair() {

        boolean isServer;
        boolean mainLoop = true;
        BufferedReader input;
        OutputStream output;
        Scanner scanner = new Scanner(System.in);

        while (mainLoop) {
            try {
                if (serverSocket != null) {
                    s = serverSocket.accept();
                    isServer = true;
                    LOGGER.info("Connected new client " + s.getRemoteSocketAddress());
                } else {
                    s = makeSocket();
                    isServer = false;
                    LOGGER.info("Connected to server " + s.getRemoteSocketAddress());
                }

                input = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                output = s.getOutputStream();

                while (!s.isClosed()) {
                    if (!isServer) { // isClient
                        System.out.print("Your message: ");
                        String outgoing = scanner.nextLine() + '\n';
                        output.write(outgoing.getBytes(StandardCharsets.UTF_8));
                        output.flush();
                    }
                    isServer = false;
                    System.out.println("Awaiting input...");
                    String receivedMessage = input.readLine();
                    if (receivedMessage == null) {
                        LOGGER.warn("Client disconnected: Broken Pipe");
                        s.close();
                        if (serverSocket == null) // isClient
                            mainLoop = false;
                        break;
                    }
                    System.out.println("Message recieved: " + receivedMessage);
                }
                LOGGER.info("Exiting socket loop");
                s.close();
            } catch (IOException e) {
                System.out.println("Error: " + e.getMessage());
                LOGGER.error(e);
            }
        }
        try {
            s.close();
            scanner.close();
        } catch (Exception e) {

            System.out.println("Error: " + e.getMessage());
            LOGGER.error(e);

        }
    }

    public static void main(String[] args) {

        if (!isServerBound(socketAddress)) {
            startServer();
        }
        new ClientServerPair();
    }
}
