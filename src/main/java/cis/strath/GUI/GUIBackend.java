package cis.strath.GUI;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

import cis.strath.IClient;
import cis.strath.Message;

// Someone should think of a better name than this
public class GUIBackend implements IClient {
    private String SERVER_ADDRESS;

    public String getSERVER_ADDRESS() {
        return SERVER_ADDRESS;
    }

    public int getSERVER_PORT() {
        return SERVER_PORT;
    }

    public Thread getMessageListenerThread() {
        return messageListenerThread;
    }

    private String clientName;

    public String getClientName() {
        return clientName;
    }

    private int SERVER_PORT;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread messageListenerThread;

    public GUIBackend(InetSocketAddress SOCKET_ADDRESS, String username) {
        this.SERVER_ADDRESS = SOCKET_ADDRESS.getHostString();
        this.SERVER_PORT = SOCKET_ADDRESS.getPort();
        this.clientName = username;
        connect();
    }

    public GUIBackend(String SERVER_ADDRESS, int SERVER_PORT) {
        this.SERVER_ADDRESS = SERVER_ADDRESS;
        this.SERVER_PORT = SERVER_PORT;
        connect();
    }

    public GUIBackend(String SERVER_ADDRESS, int SERVER_PORT, String username) {
        this.SERVER_ADDRESS = SERVER_ADDRESS;
        this.SERVER_PORT = SERVER_PORT;
        this.clientName = username;
        connect();
    }

    @Override
    public String connect() {
        try {
            socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

        } catch (IOException e) {
            System.err.println("Error connecting to the server: ");
            e.printStackTrace();
            stop();
        }
        return null;
    }

    @Override
    public void sendMessage(Message message) {
        if (out != null) {
            try {
                out.writeObject(message);
            } catch (IOException e) {
                e.printStackTrace();
                stop();
            }
        }
    }

    public void listenForMessages(Consumer<Message> appendMessageToUI, BiConsumer<String, Exception> showError) {
        Thread messageListener = new Thread(() -> {
            try {
                Message msg;
                try {
                    while ((msg = (Message) in.readObject()) != null) {
                        if (Thread.currentThread().isInterrupted()) {
                            return;
                        }
                        appendMessageToUI.accept(msg);
                    }
                } catch (ClassNotFoundException e) {
                    showError.accept("", e);
                }
            } catch (IOException e) {
                showError.accept("Connection lost: ", e);
            }

        });
        this.messageListenerThread = messageListener;
        messageListener.start();

    }

    @Deprecated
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
}
