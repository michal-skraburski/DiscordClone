package cis.strath;

import java.io.*;
import java.net.Socket;

public class Client implements IClient {
    private static final String SERVER_ADDRESS = "localhost";
    private static final int SERVER_PORT = 12345;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    @Override
    public void connect() {
        try {
            socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            String assignedUsername = in.readLine();
            System.out.println("Connected to the chat server. Assigned username: " + assignedUsername);

            new Thread(this::receiveMessages).start();

        } catch (IOException e) {
            System.err.println("Error connecting to the server: " + e.getMessage());
        }
    }

    @Override
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    @Override
    public void receiveMessages() {
        try {
            String message;
            while ((message = in.readLine()) != null) {
                System.out.println(message);
            }
        } catch (IOException e) {
            System.err.println("Connection closed.");
        } finally {
            disconnect();
        }
    }

    @Override
    public void disconnect() {
        try {
            if (socket != null) {
                socket.close();
            }
            System.out.println("Disconnected from the server.");
        } catch (IOException e) {
            System.err.println("Error disconnecting: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        IClient client = new Client();
        client.connect();

        BufferedReader consoleInput = new BufferedReader(new InputStreamReader(System.in));
        try {
            while (true) {
                String message = consoleInput.readLine();
                if (message.equalsIgnoreCase("/quit")) {
                    client.disconnect();
                    break;
                }
                client.sendMessage(message);
            }
        } catch (IOException e) {
            System.err.println("Error reading input: " + e.getMessage());
        }
    }
}
