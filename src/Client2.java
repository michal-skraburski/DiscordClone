import java.io.*;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Scanner;

public class Client2 {
    private static int PORT = 12345;

    public static void main(String[] args) {
        try {
            // Try to be the server first
            ServerSocket serverSocket = null;
            Socket socket;
            String role;

            try {
                serverSocket = new ServerSocket(PORT);
                System.out.println("Running as first instance (server)");
                socket = serverSocket.accept();
                role = "Server";
            } catch (BindException e) {
                System.out.println("Running as second instance (client)");
                socket = new Socket("localhost", PORT);
                role = "Client";
            }

            // Set up input/output
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), "UTF-8"));
            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
            Scanner scanner = new Scanner(System.in);

            // Take turns sending and receiving
            System.out.println("Chat started. Take turns sending messages.");
            while (true) {
                // Server sends first, then receives
                // Client receives first, then sends
                if (role.equals("Server")) {
                    System.out.print("Your message: ");
                    String outgoing = scanner.nextLine();
                    out.println(outgoing);

                    String incoming = in.readLine();
                    if (incoming == null) break;
                    System.out.println("Received: " + incoming);
                } else {
                    String incoming = in.readLine();
                    if (incoming == null) break;
                    System.out.println("Received: " + incoming);

                    System.out.print("Your message: ");
                    String outgoing = scanner.nextLine();
                    out.println(outgoing);
                }
            }

            socket.close();
            if (serverSocket != null) serverSocket.close();

        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
