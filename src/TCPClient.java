import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Scanner;

public class TCPClient {
    public static void main(String[] args) {
        String serverIP = "localhost";
        int PORT = 12345;

        try (Socket socket = new Socket(serverIP, PORT)) {
            System.out.println("Connected to " + serverIP);

            DataOutputStream dataOutputStream = new DataOutputStream(socket.getOutputStream());
            DataInputStream inputStream = new DataInputStream(socket.getInputStream());
            Scanner scanner = new Scanner(System.in);
            System.out.println("loop started.");
            while (true) {
                System.out.print("Your message: ");
                String outgoing = scanner.nextLine();
                dataOutputStream.writeUTF(outgoing);

                String incoming = inputStream.readUTF();
                System.out.println(incoming);
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
