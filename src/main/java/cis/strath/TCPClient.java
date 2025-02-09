package main.java.cis.strath;

import java.io.*;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class TCPClient {
    public static void main(String[] args) {
        String serverIP = "localhost";
        int PORT = 12345;

        try (Socket socket = new Socket(serverIP, PORT)) {
            System.out.println("Connected to " + serverIP);

            BufferedReader input = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)); // changed
            OutputStream output = socket.getOutputStream();
            Scanner scanner = new Scanner(System.in);
            System.out.println("loop started.");
            while (true) {
                System.out.print("Your message: ");
                String outgoing = scanner.nextLine() + '\n';
                output.write(outgoing.getBytes(StandardCharsets.UTF_8));

                String receivedMessage = input.readLine();
                System.out.println("Message recieved: " + receivedMessage);
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
