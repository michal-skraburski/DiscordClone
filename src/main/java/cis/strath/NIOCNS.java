package cis.strath;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.Charset;
import java.util.Iterator;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class NIOCNS {
    private static Logger LOGGER = LogManager.getLogger(NIOCNS.class);
    private static InetSocketAddress socketAddress = new InetSocketAddress("localhost", 12935);
    private static ServerSocketChannel ssc;

    private static boolean isServerBound(InetSocketAddress socketAddress) {
        Socket socket;
        try {
            socket = new Socket(socketAddress.getAddress(), socketAddress.getPort());
            socket.close();
            return true;
        } catch (IOException e) {
        }

        return false;
    }

    private static void startServer() {
        try {
            ssc = ServerSocketChannel.open();
            ssc.configureBlocking(false);
            ssc.bind(socketAddress);
            LOGGER.info("Server started on port " + socketAddress.getPort());
        } catch (IOException e) {
            LOGGER.error(e);
        }
        return;
    }

    public NIOCNS(boolean isServer) {
        if (isServer) {
            startServer();
        }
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

                        client.configureBlocking(false);
                        SelectionKey clientKey = client.register(selector, SelectionKey.OP_READ);
                    }

                    if (key.isReadable()) {
                        SocketChannel client = (SocketChannel) key.channel();
                        int BUFFER_SIZE = 1024;
                        ByteBuffer buffer = ByteBuffer.allocate(BUFFER_SIZE);
                        try {
                            int bytesRead = client.read(buffer);
                            if (bytesRead == -1) {
                                LOGGER.info("Connection closed");
                                key.cancel();
                                client.close();
                                continue;
                            }

                            buffer.flip();

                            byte[] recievedBytes = new byte[buffer.remaining()];
                            buffer.get(recievedBytes);

                            LOGGER.info("Recieved byte length: " + recievedBytes.length);
                            LOGGER.info("Recieved message: " + recievedBytes.toString());
                            key.interestOpsOr(SelectionKey.OP_WRITE);
                        } catch (SocketException e) {
                            LOGGER.error(e);
                            key.cancel();
                            client.close();
                            continue;
                        }
                    }

                    if (key.isWritable()) {
                        SocketChannel client = (SocketChannel) key.channel();
                        client.write(ByteBuffer.wrap("ack".getBytes()));

                        key.interestOps(key.interestOps() & ~SelectionKey.OP_WRITE);
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error(e);
        }

    }

    public static void main(String[] args) {
        if (!isServerBound(NIOCNS.socketAddress)) {
            new NIOCNS(true);
        }
    }

}
