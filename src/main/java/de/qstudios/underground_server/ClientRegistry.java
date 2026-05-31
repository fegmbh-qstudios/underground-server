package de.qstudios.underground_server;

import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ClientRegistry {

    // Wir speichern jetzt das ganze Client-Objekt zu jedem Channel
    private static final ConcurrentHashMap<Channel, Client> clients = new ConcurrentHashMap<>();

    public static void add(Channel channel, Client client) {
        clients.put(channel, client);
    }

    public static Client get(Channel channel) {
        return clients.get(channel);
    }

    public static void remove(Channel channel) {
        clients.remove(channel);
    }

    public static Channel getByName(Client c) {
        for (Map.Entry<Channel, Client> entry : clients.entrySet()) {
            if (entry.getValue().equals(c)) {
                return entry.getKey();
            }
            continue;
        }
        return null;
    }

    public static ArrayList<Client> getClientsByName(String name) {
        ArrayList<Client> clientsL = new ArrayList<>() {
        };
        for (Map.Entry<Channel, Client> entry : clients.entrySet()) {
            if (entry.getValue().getName().equals(name)) {
                clientsL.add(entry.getValue());
                continue;
            }
            continue;
        }
        return clientsL;
    }

    public static ArrayList<Client> getAll() {
        ArrayList<Client> clienz = new ArrayList<>();
        for (Map.Entry<Channel, Client> entry : clients.entrySet()) {
            clienz.add(entry.getValue());
        }
        return clienz;
    }
    public static Map<Channel, Client> getMap() {return clients;}
}