package cis.strath;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

public class ConsoleInputExample {
    public static void main(String[] args) {
        try (BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in))) {
            System.out.println("Type a command and press Enter (type 'exit' to quit):");

            while (true) {

                if (consoleReader.ready()) {
                    String input = consoleReader.readLine();
                    if ("exit".equalsIgnoreCase(input)) {
                        System.out.println("Exiting program.");
                        break;
                    }
                    System.out.println("You entered: " + input);
                }
                try {

                    Thread.sleep(100);
                } catch (Exception e) {

                }
                System.out.println("HEllo!");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
