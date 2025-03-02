package cis.strath;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

public class ClientConnection implements IClientConnection {
    private final Socket socket;
    private final IClientManager clientManager;
    private final InetSocketAddress clientAddress;
    private final String username;
    private PrintWriter out;
    private BufferedReader in;

    public ClientConnection(Socket socket, IClientManager clientManager, String username) {
        this.socket = socket;
        this.clientManager = clientManager;
        this.clientAddress = (InetSocketAddress) socket.getRemoteSocketAddress();
        this.username = username;
    }

    @Override
    public void sendMessage(IMessage message) {
        out.println(message);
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
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            sendMessage(new Message(username, "Welcome to the server. " + username + "!"));

            String content;
            while ((content = in.readLine()) != null) {
                System.out.println("Received from " + username + ": " + content);
                clientManager.broadcast(content, this);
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
