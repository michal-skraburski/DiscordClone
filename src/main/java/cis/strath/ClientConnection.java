package cis.strath;

import cis.strath.Common.*;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IMessage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Common.Identity;

public class ClientConnection implements IClientConnection {
    private static final Logger LOGGER = LogManager.getLogger(ClientConnection.class);
    private final Socket socket;
    private final IClientManager clientManager;
    private final InetSocketAddress clientAddress;
    private Identity identity;
    private final ObjectInputStream inputStream;
    private final ObjectOutputStream outputStream;

    public ClientConnection(Socket socket, IClientManager clientManager) throws IOException {
        this.socket = socket;
        this.clientManager = clientManager;
        this.clientAddress = (InetSocketAddress) socket.getRemoteSocketAddress();
        this.outputStream = new ObjectOutputStream(socket.getOutputStream());
        this.inputStream = new ObjectInputStream(socket.getInputStream());
    }

    @Override
    public void sendMessage(IMessage message) {
        try {
            if (outputStream == null) {
                throw new IOException("Output stream is null");
            }
            LOGGER.info("Writing message");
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
            LOGGER.info("Client connected {}, from {}", identity.username(), clientAddress);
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

    public void disconnect() {
        this.clientManager.removeClient(clientAddress);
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
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Identity getIdentity() {
        return this.identity;
    }

    public ObjectOutputStream getOutputStream() {
        return this.outputStream;
    }
}
