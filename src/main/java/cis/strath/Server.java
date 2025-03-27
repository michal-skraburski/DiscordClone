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
            serverSocket = new ServerSocket(port);
            LOGGER.info("Server started on port " + port);

            while (running) {
                Socket clientSocket = serverSocket.accept();
                LOGGER.info("New client connected: " + clientSocket.getInetAddress());

                IClientConnection clientConnection = new ClientConnection(clientSocket, clientManager);
                clientManager.addClient((InetSocketAddress) clientSocket.getRemoteSocketAddress(), clientConnection);

                sendWhiteboardState(clientConnection);

                new Thread(clientConnection).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void sendWhiteboardState(IClientConnection client) {
        try {
            Color[][] state = new Color[whiteboard.getWidth()][whiteboard.getHeight()];
            for (int x = 0; x < whiteboard.getWidth(); x++) {
                for (int y = 0; y < whiteboard.getHeight(); y++) {
                    state[x][y] = whiteboard.getPixel(x, y);
                }
            }
            Identity serverIdentity = new Identity("Server");
            WhiteboardMessage message = new WhiteboardMessage(WhiteboardMessage.Type.REQUEST_STATE, state,
                    serverIdentity);
            client.sendMessage(message);
        } catch (IOException e) {
            LOGGER.error("Failed to send whiteboard state to client", e);
        }
    }

    public void handleWhiteboardMessage(WhiteboardMessage message, IClientConnection sender) {
        switch (message.getType()) {
            case DRAW_PIXEL:
                whiteboard.drawPixel(message.getX1(), message.getY1(), message.getColor());
                broadcastWhiteboardMessage(message, sender);
                break;
            case DRAW_LINE:
                whiteboard.drawLine(message.getX1(), message.getY1(), message.getX2(), message.getY2(),
                        message.getColor());
                broadcastWhiteboardMessage(message, sender);
                break;
            case CLEAR:
                whiteboard.clear();
                broadcastWhiteboardMessage(message, sender);
                break;
            case REQUEST_STATE:
                sendWhiteboardState(sender);
                break;
        }
    }

    private void broadcastWhiteboardMessage(WhiteboardMessage message, IClientConnection sender) {
        try {
            for (IClientConnection client : clientManager.getClients()) {
                if (client != sender) {
                    client.sendMessage(message);
                }
            }
        } catch (IOException e) {
            LOGGER.error("Failed to broadcast whiteboard message", e);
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
