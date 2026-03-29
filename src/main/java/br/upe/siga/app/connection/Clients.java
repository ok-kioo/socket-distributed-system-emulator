package br.upe.siga.app.connection;

import java.net.Socket;
import java.util.Map;
import java.util.HashMap;

public class Clients {
    private static final Map<String, Socket> clients = new HashMap<>();

    public static void add(String ip, Socket s) {
        clients.put(ip, s);
    }

    public static void remove(String ip) {
        clients.remove(ip);
    }

    public static Map<String, Socket> getClients() {
        return clients;
    }
}
