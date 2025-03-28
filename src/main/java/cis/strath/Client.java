package cis.strath;

import java.io.*;
import java.net.Socket;

import cis.strath.Common.Identity;
import cis.strath.Common.Message;
import cis.strath.Interface.IClient;
import cis.strath.Interface.IMessage;

@Deprecated
public class Client implements IClient {
    private static final String SERVER_ADDRESS = "localhost";
    private static final int SERVER_PORT = 12345;
    private Socket socket;
    private Identity identity;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    @Override
    public String connect() {

        String assignedUsername = "default, failure to get username";
        try {
            socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            try {
                Object loaded = in.readObject();
                if (loaded instanceof Identity) {
                    assignedUsername = ((Identity) loaded).username();
                } else {
                    throw new ClassNotFoundException("Found incorrect class");
                }
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
            }
            System.out.println("Connected to the chat server. Assigned username: " + assignedUsername);

            new Thread(this::receiveMessages).start();

        } catch (IOException e) {
            System.err.println("Error connecting to the server: ");
            e.printStackTrace();
            stop();
        }

        return assignedUsername;

    }

    @Override
    public void sendMessage(IMessage message) {
        if (out != null) {
            try {
                out.writeObject(message);
            } catch (IOException e) {
                e.printStackTrace();
                stop();
            }
        }
    }

    @Override
    public void receiveMessages() {
        try {
            Object message;
            try {
                while ((message = in.readObject()) != null) {
                    System.out.println(((Message) message).content());
                }
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
                stop();
            }

        } catch (IOException e) {
            System.err.println("Connection closed.");
        } finally {
            stop();
        }
    }

    @Override
    public void stop() {
        disconnect();
        System.exit(0);
    }

    @Override
    public void disconnect() {
        try {
            if (socket != null) {
                socket.close();
            }
            System.out.println("Disconnected from the server.");
        } catch (IOException e) {
            System.err.println("Error disconnecting: ");
            e.printStackTrace();
            stop();
        }
    }

    @Override
    public Identity getIdentity() {
        return identity;
    }

    // @deprecated
    /*
     * public static void main(String[] args) {
     * IClient client = new Client();
     * String username = client.connect();
     * 
     * BufferedReader consoleInput = new BufferedReader(new
     * InputStreamReader(System.in));
     * try {
     * 
     * while (true) {
     * Message message = new Message(username, consoleInput.readLine());
     * if (message.content().equalsIgnoreCase("/quit")) {
     * client.disconnect();
     * break;
     * }
     * client.sendMessage(message);
     * }
     * } catch (IOException e) {
     * System.err.println("Error reading input: " + e.getMessage());
     * e.printStackTrace();
     * }
     * }
     */
}
