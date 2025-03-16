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

public class ClientConnection implements IClientConnection {
    private static final Logger LOGGER = LogManager.getLogger(ClientConnection.class);
    private final Socket socket;
    private final IClientManager clientManager;
    private final InetSocketAddress clientAddress;
    private Identity identity;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public ClientConnection(Socket socket, IClientManager clientManager) {
        this.socket = socket;
        this.clientManager = clientManager;
        this.clientAddress = (InetSocketAddress) socket.getRemoteSocketAddress();
    }

    @Override
    public void sendMessage(IMessage message) {
        try {
            out.writeObject(message);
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
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            Identity identity = null;
            try {
                while ((identity = (Identity) in.readObject()) != null) {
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

            List<IMessage> chatHistory = clientManager.getChat().getChatHistory();
            sendMessage(new SystemMessage("Welcome to the server. " + identity.username() + "!"));
            sendMessage(new BulkMessage(chatHistory));
            clientManager.broadcast(new SystemMessage("New user joined the channel: " + identity.username()), this);

            IMessage message;
            try {
                while ((message = (IMessage) in.readObject()) != null) {
                    if (message instanceof Message) {
                        Message textMessage = (Message) message;
                        System.out.println("Received from " + identity.username() + ": " + textMessage.content());
                    } else if (message instanceof FileMessage) {
                        FileMessage fileMsg = (FileMessage) message;
                        System.out.println("Received file from " + identity.username() + ": " + fileMsg.fileName());
                    }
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

    private void disconnect() {
        try {
            in.close();
        } catch (Exception e) {
            LOGGER.trace(e);
        }
        try {
            out.close();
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
    public Identity getIdentity() {
        return this.identity;
    }
}
