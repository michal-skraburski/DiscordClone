package cis.strath;

import java.io.IOException;
import java.net.*;
import java.util.UUID;
import java.awt.Color;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IServer;
import cis.strath.Common.WhiteboardState;
import cis.strath.Common.WhiteboardMessage;
import cis.strath.Common.Identity;

public class Server implements IServer {
    private final static Logger LOGGER = LogManager.getLogger(Server.class);
    private final int port;
    private ServerSocket serverSocket;
    private final IClientManager clientManager;
    private final IChat chat;
    private final WhiteboardState whiteboard;
    private boolean running = true;

    public Server(int port) {
        this.port = port;
        this.chat = new Chat();
        this.clientManager = new ClientManager(chat);
        this.whiteboard = new WhiteboardState();
    }

    public static InetAddress getLocalAddress() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("google.com", 80));
            return socket.getLocalAddress();
        } catch (IOException e) {
            LOGGER.error(e);
        }
        return null;
    }

    @Override
    public void run() {
        startServer();
    }

    @Override
    public void startServer() {
        try {
		// port 0, bind to any available port
		// backlog 0, sets it to default: 50
		// Fetch the machines ip address
            serverSocket = new ServerSocket(0, 0, getLocalAddress());
            LOGGER.info("Server started on {}", serverSocket.getLocalSocketAddress());

            while (running) {
                Socket clientSocket = serverSocket.accept();
                LOGGER.info("New client connected: " + clientSocket.getInetAddress());

                IClientConnection clientConnection = new ClientConnection(clientSocket, clientManager);
                clientManager.addClient((InetSocketAddress) clientSocket.getRemoteSocketAddress(), clientConnection);

                new Thread(clientConnection).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void stopServer() {
        running = false;
        try {
            serverSocket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        int port = 12345;
        IServer server = new Server(port);
        server.startServer();
    }
}
