package br.upe.siga.app;

import br.upe.siga.app.connection.ConnectionService;
import br.upe.siga.app.response.IOService;

import java.net.Socket;

public class App {
    public static void main(String[] args) throws Exception {
        int port = 12345;
        ConnectionService connectionService = new ConnectionService(port);
        IOService ioService = new IOService();

        while (!connectionService.getServerSocket().isClosed()) {
            Socket clientSocket = connectionService.startConnection();

            new Thread(() -> {
                try {
                    ioService.handleClient(clientSocket);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }
    }
}