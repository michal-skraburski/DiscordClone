package cis.strath;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import cis.strath.Common.WhiteboardMessage;
import cis.strath.Common.Message;
import cis.strath.Interface.IChat;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IClientManager;
import cis.strath.Interface.IMessage;

public class ClientManager implements IClientManager {
    // TODO: Take the this class out for an easy mark
    private final OurConcurrentHashMap<InetSocketAddress, IClientConnection> clients = new OurConcurrentHashMap<>();
    private final IChat chat;

    public ClientManager(IChat chat) {
        this.chat = chat;
    }

    public IChat getChat() {
        return chat;
    }

    @Override
    public void addClient(InetSocketAddress clientAddress, IClientConnection client) {
        clients.put(clientAddress, client);
        System.out.println("Client added: " + clientAddress + ". Total clients: " + clients.size());
    }

    @Override
    public void removeClient(InetSocketAddress clientAddress) {
        clients.remove(clientAddress);
        System.out.println("Client removed: " + clientAddress + ". Total clients: " + clients.size());
    }

    @Override
    public void broadcast(IMessage message, IClientConnection sender) throws InterruptedException {
        if (message instanceof Message) {
            // Do not add System messages
            chat.addMessage((Message) message);
        }

        List<IClientConnection> clientsCopy = new ArrayList<>(clients.values());
        
        for (IClientConnection client : clientsCopy) {
            if (client != sender) {
                try {
                    IMessage messageCopy;
                    if (message instanceof Message) {
                        Message m = (Message) message;
                        messageCopy = new Message(m.identity(), m.content());
                    } else if (message instanceof WhiteboardMessage) {
                        WhiteboardMessage wm = (WhiteboardMessage) message;
                        if (wm.getState() != null) {
                            messageCopy = new WhiteboardMessage(wm.getType(), wm.getState(), wm.getIdentity());
                        } else {
                            messageCopy = new WhiteboardMessage(wm.getType(), wm.getX1(), wm.getY1(), 
                                                              wm.getX2(), wm.getY2(), wm.getColor(), wm.getIdentity());
                        }
                    } else {
                        messageCopy = message; // For other message types
                    }
                    client.sendMessage(messageCopy);
                } catch (IOException e) {
                    System.out.println("Failed to send to client, removing: " + client.getAddress());
                    removeClient(client.getAddress());
                }
            }
        }
    }

    @Override
    public int getClientCount() {
        return clients.size();
    }

    @Override
    public Collection<IClientConnection> getClients() {
        return clients.values();
    }
}
