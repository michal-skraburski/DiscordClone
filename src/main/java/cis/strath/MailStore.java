package cis.strath;

import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MailStore {
    private static final ConcurrentHashMap<String, List<String>> chatHistory = new ConcurrentHashMap<>();
    private static final Logger LOGGER = LogManager.getLogger(MailStore.class);

    // store a public message
    public static void storeMessage(String message) {
        chatHistory.computeIfAbsent("global", k -> new ArrayList<>()).add(message);
        System.out.println("[MailStore] Stored message: " + message); // Debugging
    }

    // retrieve stored messages
    public static List<String> getChatHistory() {
        return new ArrayList<>(chatHistory.getOrDefault("global", new ArrayList<>()));
    }
}
