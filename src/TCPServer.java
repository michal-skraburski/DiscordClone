import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class TCPServer {
    public static void main(String[] args) {
        int PORT = 12345;

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Listening on port " + PORT);

            while (true) {
                try (Socket clientSocket = serverSocket.accept()) {
                    System.out.println("New client connected");

                    DataInputStream dataInputStream = new DataInputStream(clientSocket.getInputStream());
                    DataOutputStream dataOutputStream = new DataOutputStream(clientSocket.getOutputStream());

                    while (true) {
                        String receivedMessage = dataInputStream.readUTF();
                        System.out.println("Received message: " + receivedMessage);

                        String modifiedString = receivedMessage.toUpperCase();

                        dataOutputStream.writeUTF(modifiedString);
                        System.out.println("Message modified: " + modifiedString);

                    }



//                    int receivedInt = dataInputStream.readInt();
//                    System.out.println("Received int: " + receivedInt);
//
//                    int modifiedInt = receivedInt * 2;
//                    dataOutputStream.writeInt(modifiedInt);
//                    System.out.println("Message modified: " + modifiedInt);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }

            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
