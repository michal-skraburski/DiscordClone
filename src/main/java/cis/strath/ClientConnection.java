package cis.strath;

import cis.strath.Common.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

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
    public void sendMessage(Message message) {
        try {
            out.writeObject(message);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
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
                    this.identity = identity;
                    LOGGER.info("Reading identity now", identity.toString());
                    break;
                }
            } catch (ClassNotFoundException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }

            sendMessage(new Message(identity.username(), "Welcome to the server. " + identity.username() + "!"));

            Message message;

            try {
                while ((message = (Message) in.readObject()) != null) {
                    System.out.println("Received from " + identity.username() + ": " + message.content());
                    clientManager.broadcast(message, this);
                }
            } catch (ClassNotFoundException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            disconnect();
        }
    }

    private void disconnect() {
        try {
            in.close();
            out.close();
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        clientManager.removeClient(clientAddress);
    }

    @Override
    public Identity getIdentity() {
        return this.identity;
    }
}
