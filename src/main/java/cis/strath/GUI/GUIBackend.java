package cis.strath.GUI;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cis.strath.Interface.IClient;
import cis.strath.Interface.ICompiledMessage;
import cis.strath.Interface.ISpecialObject;
import cis.strath.Common.*;

// Someone should think of a better name than this
public class GUIBackend implements IClient {
    private String SERVER_ADDRESS;
    private boolean running;

    public boolean isRunning() {
        return running;
    }

    private final Logger LOGGER = LogManager.getLogger(GUIBackend.class);

    public String getSERVER_ADDRESS() {
        return SERVER_ADDRESS;
    }

    public int getSERVER_PORT() {
        return SERVER_PORT;
    }

    public Thread getMessageListenerThread() {
        return messageListenerThread;
    }

    private Identity identity;

    public Identity getIdentity() {
        return identity;
    }

    private int SERVER_PORT;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread messageListenerThread;

    public GUIBackend(InetSocketAddress SOCKET_ADDRESS, Identity identity) throws IOException {
        this.SERVER_ADDRESS = SOCKET_ADDRESS.getHostString();
        this.SERVER_PORT = SOCKET_ADDRESS.getPort();
        this.identity = identity;
        this.running = true;
        connect();
    }

    public GUIBackend(String SERVER_ADDRESS, int SERVER_PORT) throws IOException {
        String defaultName = "Anonymous" + ((int) (Math.random() * 1000));

        this.SERVER_ADDRESS = SERVER_ADDRESS;
        this.SERVER_PORT = SERVER_PORT;
        this.identity = new Identity(defaultName);
        this.running = true;
        connect();
    }

    public GUIBackend(String SERVER_ADDRESS, int SERVER_PORT, Identity identity) throws IOException {
        this.SERVER_ADDRESS = SERVER_ADDRESS;
        this.SERVER_PORT = SERVER_PORT;
        this.identity = identity;
        this.running = true;
        connect();
    }

    @Override
    public String connect() throws IOException {
        try {
            socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
        } catch (IOException e) {
            LOGGER.error("Error connecting to the server: ", e);
            stop();
            throw e;
        }
        return null;
    }

    public void sendIdentity() throws IOException {
        try {
            out.writeObject(this.identity);
        } catch (IOException e) {
            LOGGER.error("Error sending Identity", e);
            stop();
            throw e;
        }
    }

    public Message generateMsg(String content) {
        return new Message(identity, content);
    }

    @Override
    public void sendMessage(ICompiledMessage message) throws IOException {
        if (out != null) {
            try {
                out.writeObject(message);
            } catch (IOException e) {
                e.printStackTrace();
                stop();
                throw e;
            }
        }
    }

    public void listenForMessages(Consumer<ICompiledMessage> appendMessageToUI,
            BiConsumer<String, Exception> showError) {
        Thread messageListener = new Thread(() -> {
            try {
                Object msg;
                // NOTE: This should be a bit more dynamic to be able to accept different bits
                // of classes
                while ((msg = in.readObject()) != null) {
                    if (Thread.currentThread().isInterrupted()) {
                        return;
                    }

                    if (msg instanceof ICompiledMessage) {
                        appendMessageToUI.accept((ICompiledMessage) msg);
                    } else if (msg instanceof ISpecialObject) {
                        if (msg instanceof BulkMessage) {
                            List<Message> msgs = ((BulkMessage) msg).messages();
                            msgs.forEach((historyMsg) -> appendMessageToUI.accept((ICompiledMessage) historyMsg));
                        }
                    }
                }

            } catch (IOException e) {
                LOGGER.error(e);
                showError.accept("Connection lost: ", e);
                stop();
            } catch (ClassNotFoundException e) {
                LOGGER.error(e);
                showError.accept("Error recieving data: ", e);
                stop();
            }

        });
        this.messageListenerThread = messageListener;
        messageListener.start();

    }

    /*
     * @deprecated
     * This method is deprecated in favor of `listenForMessages()`
     */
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
            LOGGER.error("Connection closed.", e);
        } finally {
            stop();
        }
    }

    @Override
    public void stop() {
        running = false;
        try {
            out.close();
        } catch (IOException e) {
            LOGGER.error("While closing: ", e);
        }
        try {
            in.close();
        } catch (IOException e) {
            LOGGER.error("While closing: ", e);

        }
        disconnect();
    }

    @Override
    public void disconnect() {
        try {
            if (socket != null) {
                socket.close();
            }
            LOGGER.info("Disconnected from the server.");
        } catch (IOException e) {
            LOGGER.error("Error disconnecting: ", e);
            stop();
        }
    }
}
