package cis.strath;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class NIOServer {
    private static Logger LOGGER = LogManager.getLogger(NIOServer.class);
    protected static InetSocketAddress socketAddress = new InetSocketAddress("localhost", 12935);
    protected static ServerSocketChannel ssc;

    private static void startServer() {
        try {
            ssc = ServerSocketChannel.open();
            ssc.configureBlocking(false);
            ssc.bind(socketAddress);
            LOGGER.info("Server started on port " + socketAddress.getPort());
        } catch (IOException e) {
            LOGGER.error(e);
        }
    }

    public NIOServer() {
        startServer();

        try {
            Selector selector = Selector.open();
            ssc.register(selector, SelectionKey.OP_ACCEPT);

            while (true) {
                int readyCount = selector.select();
                if (readyCount < 1)
                    continue;

                Set<SelectionKey> readyKeys = selector.selectedKeys();
                Iterator<SelectionKey> it = readyKeys.iterator();

                while (it.hasNext()) {
                    SelectionKey key = it.next();
                    it.remove();

                    if (key.isAcceptable()) {
                        LOGGER.info("Accepting connection");
                        ServerSocketChannel server = (ServerSocketChannel) key.channel();
                        SocketChannel client = server.accept();
                        if (client != null) {
                            client.configureBlocking(false);
                            client.register(selector, SelectionKey.OP_READ);
                            LOGGER.info("New client connected: " + client.getRemoteAddress());

                            // Auto-send chat history when a client connects
                            List<String> storedMessages = MailStore.getChatHistory();
                            if (!storedMessages.isEmpty()) {
                                StringBuilder historyBuilder = new StringBuilder();
                                for (String msg : storedMessages) {
                                    historyBuilder.append(msg).append("\n");
                                }
                                client.write(ByteBuffer.wrap(historyBuilder.toString().getBytes(StandardCharsets.UTF_8)));
                                LOGGER.info("[NIOServer] Sent chat history to client: " + client.getRemoteAddress());
                            }
                        }
                    }

                    if (key.isReadable()) {
                        SocketChannel sender = (SocketChannel) key.channel();
                        int BUFFER_SIZE = 1024;
                        ByteBuffer buffer = ByteBuffer.allocate(BUFFER_SIZE);
                        try {
                            int bytesRead = sender.read(buffer);
                            if (bytesRead == -1) {
                                LOGGER.info("Connection closed: " + sender.getRemoteAddress());
                                key.cancel();
                                sender.close();
                                continue;
                            }

                            buffer.flip();
                            byte[] receivedBytes = new byte[buffer.remaining()];
                            buffer.get(receivedBytes);
                            String message = new String(receivedBytes, StandardCharsets.UTF_8);
                            LOGGER.info("Received message: " + message);

                            //store the message globally
                            MailStore.storeMessage(message);

                            // Broadcast the message to all other clients
                            for (SelectionKey k : selector.keys()) {
                                if (k.channel() instanceof SocketChannel) {
                                    SocketChannel clientChannel = (SocketChannel) k.channel();

                                    // Dont send to the sender
                                    if (clientChannel.equals(sender)) {
                                        continue;
                                    }
                                    try {
                                        clientChannel.write(ByteBuffer.wrap(message.getBytes(StandardCharsets.UTF_8)));
                                    } catch (IOException e) {
                                        LOGGER.error("Error writing to client: " + e.getMessage());
                                        k.cancel();
                                        clientChannel.close();
                                    }
                                }
                            }
                        } catch (SocketException e) {
                            LOGGER.error(e);
                            key.cancel();
                            sender.close();
                        }
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error(e);
        }
    }
}
