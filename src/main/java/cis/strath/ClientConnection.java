package cis.strath;

import cis.strath.Common.*;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IMessage;

import java.awt.Color;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Interface.IChat;

public class ClientConnection implements IClientConnection {
    private static final Logger LOGGER = LogManager.getLogger(ClientConnection.class);
    private final Socket socket;
    private final IClientManager clientManager;
    private final InetSocketAddress clientAddress;
    private Identity identity;
    private final ObjectInputStream inputStream;
    private final ObjectOutputStream outputStream;
    private final WhiteboardState whiteboard;

    public ClientConnection(Socket socket, IClientManager clientManager) throws IOException {
        this.socket = socket;
        this.clientManager = clientManager;
        this.clientAddress = (InetSocketAddress) socket.getRemoteSocketAddress();
        this.whiteboard = new WhiteboardState();

        this.outputStream = new ObjectOutputStream(socket.getOutputStream());
        this.inputStream = new ObjectInputStream(socket.getInputStream());
    }

    @Override
    public void sendMessage(IMessage message) {
        try {
            outputStream.writeObject(message);
        } catch (IOException e) {
            LOGGER.trace(e);
        }
    }

    @Override
    public InetSocketAddress getAddress() {
        return clientAddress;
    }

    public boolean isClient() {
        if (clientManager == null) {
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void run() {
        try {
            Identity identity = null;
            try {
                while ((identity = (Identity) inputStream.readObject()) != null) {
                    if (identity instanceof Identity) {
                        this.identity = identity;
                        break;
                    } else {
                        throw new ClassNotFoundException("Found incorrect class");
                    }
                }
            } catch (ClassNotFoundException e) {
                LOGGER.trace(e);
            }

            List<Message> chatHistory = clientManager.getChat().getChatHistory();
            sendMessage(new SystemMessage("Welcome to the server. " + identity.username() + "!"));
            sendMessage(new BulkMessage(chatHistory));
            clientManager.broadcast(new SystemMessage("New user joined the channel: " + identity.username()), this);

            IMessage message;
            try {
                while ((message = (IMessage) inputStream.readObject()) != null) {
                    // System.out.println("Received from " + identity.username() + ": " +
                    // message.content());
                    clientManager.broadcast(message, this);
                }
            } catch (ClassNotFoundException e) {
                LOGGER.trace(e);
            }
        } catch (IOException e) {
            LOGGER.trace(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            disconnect();
        }
    }

    private void handleWhiteboardMessage(WhiteboardMessage message) {
        switch (message.getType()) {
            case DRAW_PIXEL:
                whiteboard.drawPixel(message.getX1(), message.getY1(), message.getColor());
                break;
            case DRAW_LINE:
                whiteboard.drawLine(message.getX1(), message.getY1(), message.getX2(), message.getY2(),
                        message.getColor());
                break;
            case CLEAR:
                whiteboard.clear();
                break;
            case REQUEST_STATE:
                if (message.getState() != null) {
                    Color[][] state = message.getState();
                    for (int x = 0; x < whiteboard.getWidth(); x++) {
                        for (int y = 0; y < whiteboard.getHeight(); y++) {
                            whiteboard.drawPixel(x, y, state[x][y]);
                        }
                    }
                } else if (clientManager != null) {
                    Color[][] state = new Color[whiteboard.getWidth()][whiteboard.getHeight()];
                    for (int x = 0; x < whiteboard.getWidth(); x++) {
                        for (int y = 0; y < whiteboard.getHeight(); y++) {
                            state[x][y] = whiteboard.getPixel(x, y);
                        }
                    }
                    sendMessage(new WhiteboardMessage(WhiteboardMessage.Type.REQUEST_STATE, state, identity));
                }
                break;
        }
    }

    public void disconnect() {
        try {
            inputStream.close();
        } catch (Exception e) {
            LOGGER.trace(e);
        }
        try {
            outputStream.close();
        } catch (Exception e) {
            LOGGER.trace(e);
        }
        try {
            socket.close();
        } catch (IOException e) {
            LOGGER.trace(e);
        }

        clientManager.removeClient(clientAddress);
        try {
            clientManager.broadcast(new SystemMessage("User left the channel: " + identity.username()), this);
        } catch (InterruptedException e) {
            LOGGER.trace(e);
        }
    }

    @Override
    public void sendMessage(Object message) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Identity getIdentity() {
        return this.identity;
    }

    @Override
    public WhiteboardState getWhiteboard() {
        return this.whiteboard;
    }

    public ObjectOutputStream getOutputStream() {
        return this.outputStream;
    }
}
