package br.upe.siga.app.connection;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ConnectionService {
    private final ServerSocket serverSocket;

    public ConnectionService(int port) throws Exception {
        this.serverSocket = new ServerSocket(port);
        System.out.println("Server started on port " + port);
    }

    public Socket startConnection() throws IOException {
        Socket socket = this.serverSocket.accept();
        System.out.println("Socket accepted from " + socket.getInetAddress().getHostAddress());
        return socket;
    }

    public void closeConnection(Socket socket) {
        try {
            if (!socket.isClosed()) {
                socket.close();
                System.out.println("Socket closed.");
                Clients.remove(socket.getInetAddress().getHostAddress());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    public void closeServer() throws Exception {
        if (this.serverSocket != null && !this.serverSocket.isClosed()) {
            this.serverSocket.close();
            System.out.println("Server socket closed.");
        }
    }

    public ServerSocket getServerSocket(){
        return this.serverSocket;
    }

}
