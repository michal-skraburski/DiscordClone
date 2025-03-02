package cis.strath;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

public class ClientConnection implements IClientConnection {
    private final Socket socket;
    private final IClientManager clientManager;
    private final InetSocketAddress clientAddress;
    private final String username;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public ClientConnection(Socket socket, IClientManager clientManager, String username) {
        this.socket = socket;
        this.clientManager = clientManager;
        this.clientAddress = (InetSocketAddress) socket.getRemoteSocketAddress();
        this.username = username;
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
    public String getUsername() {
        return username;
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

            sendMessage(new Message(username, "Welcome to the server. " + username + "!"));

            Message message;

            try {
                while ((message = (Message) in.readObject()) != null) {
                    System.out.println("Received from " + username + ": " + message.content());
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
}
