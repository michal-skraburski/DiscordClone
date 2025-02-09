package main.java.cis.strath;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class TCPServer {
    public static void main(String[] args) {
        int PORT = 12345;

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Listening on port " + PORT);

            while (true) {
                try (Socket clientSocket = serverSocket.accept()) {
                    System.out.println("New client connected");

                    BufferedReader input = new BufferedReader(
                            new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8)); // changed
                    OutputStream output = clientSocket.getOutputStream();
                    Scanner scanner = new Scanner(System.in);

                    while (true) {

                        String receivedMessage = input.readLine();
                        System.out.println("Received message: " + receivedMessage);

                        System.out.print("Your message: ");
                        String outgoing = scanner.nextLine();
                        output.write(outgoing.getBytes(StandardCharsets.UTF_8));

                    }

                } catch (Exception e) {
                    throw new RuntimeException(e);
                }

            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
