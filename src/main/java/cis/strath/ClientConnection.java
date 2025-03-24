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
import cis.strath.Common.WhiteboardMessage;
import cis.strath.Common.WhiteboardState;
import cis.strath.Common.Identity;

public class ClientConnection implements IClientConnection {
    private static final Logger LOGGER = LogManager.getLogger(ClientConnection.class);
    private final Socket socket;
    private final IClientManager clientManager;
    private final InetSocketAddress clientAddress;
    private Identity identity;
    private final ObjectInputStream inputStream;
    private final ObjectOutputStream outputStream;
    private final WhiteboardState whiteboard;
    private boolean running = true;
    private Consumer<IMessage> messageHandler = msg -> {
    };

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

    @Override
    public void run() {
        try {
            try {
                Object firstMessage = inputStream.readObject();
                if (firstMessage instanceof Identity) {
                    this.identity = (Identity) firstMessage;
                } else if (firstMessage instanceof IMessage) {
                    IMessage msg = (IMessage) firstMessage;
                    this.identity = new Identity(msg.username());
                } else {
                    throw new ClassNotFoundException("First message must be Identity or IMessage");
                }

                if (clientManager != null) {
                    List<Message> chatHistory = clientManager.getChat().getChatHistory();
                    sendMessage(new SystemMessage("Welcome to the server. " + identity.username() + "!"));
                    sendMessage(new BulkMessage(chatHistory));
                    clientManager.broadcast(new SystemMessage("New user joined the channel: " + identity.username()),
                            this);
                } else {
                    sendMessage(new SystemMessage("Connected as " + identity.username()));
                }

                while (running) {
                    try {
                        Object message = inputStream.readObject();
                        handleMessage(message);
                    } catch (EOFException e) {
                        LOGGER.info("Connection closed by peer");
                        break;
                    } catch (Exception e) {
                        LOGGER.error("Error reading message", e);
                        break;
                    }
                }
            } catch (ClassNotFoundException e) {
                LOGGER.trace(e);
            }

        } catch (IOException e) {
            LOGGER.trace(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            close();
        }
    }

    public Consumer<IMessage> getMessageHandler() {
        return messageHandler;
    }

    public void setMessageHandler(Consumer<IMessage> handler) {
        this.messageHandler = handler != null ? handler : msg -> {
        };
    }

    public void handleMessage(Object message) {
        if (clientManager != null) { // If I am the server, then echo what was sent to me.
            try {
                if (message instanceof WhiteboardMessage) {
                    clientManager.broadcast((WhiteboardMessage) message, null);
                } else if (message instanceof Message) {
                    clientManager.broadcast((Message) message, null);
                }
            } catch (InterruptedException e) {
                LOGGER.error("Error broadcasting message", e);
            }
        }

        // Handle any client usages
        if (message instanceof WhiteboardMessage) {
            // Combining Client and Server logic like this seems like a nightmare
            handleWhiteboardMessage((WhiteboardMessage) message);
        } else if (message instanceof Message || message instanceof SystemMessage) {
            // Why like this? Why not just check if I am the client? Do we use this later?
            messageHandler.accept((IMessage) message);
        } else if (message instanceof BulkMessage) {
            BulkMessage bulk = (BulkMessage) message;
            // This is a nice recursive bonus, but when will the client ever send a bulk message? Maybe images?
            for (Message msg : bulk.messages()) {
                handleMessage(msg);
            }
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

    @Override
    public void close() {
        if (!running) {
            return;
        }
        running = false;

        try {
            if (identity != null && clientManager != null) {
                clientManager.removeClient(clientAddress);
                clientManager.broadcast(new SystemMessage("User left the channel: " + identity.username()), this);
            }
        } catch (InterruptedException e) {
            LOGGER.trace(e);
        }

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
    }

    @Override
    public void sendMessage(Object message) {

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
