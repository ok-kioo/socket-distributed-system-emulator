package br.upe.siga.dispatcher;

import java.io.*;
import java.net.Socket;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class Dispatcher {

    private final ServerSocket serverSocket;
    private final List<String> instances = new CopyOnWriteArrayList<>();
    private final AtomicInteger index = new AtomicInteger(0);
    private final AtomicInteger activeRequests = new AtomicInteger(0);

    private final int SCALE_THRESHOLD = 50;

    public Dispatcher(int port, List<String> initialInstances) throws IOException {
        this.serverSocket = new ServerSocket(port);
        this.instances.addAll(initialInstances);

        startAutoScaler();

        System.out.println("Dispatcher running on port " + port);
    }

    public void start() {
        while (!serverSocket.isClosed()) {
            try {
                Socket clientSocket = serverSocket.accept();

                activeRequests.incrementAndGet();

                new Thread(() -> handle(clientSocket)).start();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void handle(Socket clientSocket) {
        String target = selectInstance();

        if (target == null) {
            close(clientSocket);
            return;
        }

        String[] parts = target.split(":");
        String host = parts[0];
        int port = Integer.parseInt(parts[1]);

        try (Socket backend = new Socket(host, port)) {
            //Full duplex
            Thread t1 = new Thread(() -> forward(clientSocket, backend));
            Thread t2 = new Thread(() -> forward(backend, clientSocket));

            t1.start();
            t2.start();

            t1.join();
            t2.join();

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            activeRequests.decrementAndGet();
            close(clientSocket);
        }
    }

    private String selectInstance() {
        if (instances.isEmpty()) return null;

        int i = Math.abs(index.getAndIncrement() % instances.size());
        return instances.get(i);
    }

    private void forward(Socket in, Socket out) {
        try {
            InputStream is = in.getInputStream();
            OutputStream os = out.getOutputStream();

            byte[] buffer = new byte[8192];
            int read;

            while ((read = is.read(buffer)) != -1) {
                os.write(buffer, 0, read);
                os.flush();
            }

        } catch (IOException ignored) {}
    }

    private void close(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {}
    }

    private void startAutoScaler() {
        new Thread(() -> {
            while (true) {
                try {
                    if (activeRequests.get() > SCALE_THRESHOLD && instances.size() < 5) {
                        scaleUp();
                    }

                    Thread.sleep(2000);

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void scaleUp() {
        try {

            Process process = Runtime.getRuntime().exec(
                    "docker run -d --network ws-network websocket-app"
            );

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream())
            );

            // Comando retorna o id do container criado
            String containerId = reader.readLine();

            Thread.sleep(3000);

            // Pega o IP interno do container na rede
            String ip = getContainerIP(containerId);

            if (ip != null) {
                String instance = ip + ":12345";

                if (healthCheck(instance)) {
                    instances.add(instance);
                    System.out.println("New instance added: " + instance);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String getContainerIP(String containerId) throws Exception {
        String[] cmd = {
                "docker", "inspect",
                "-f", "{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}",
                containerId
        };

        Process process = Runtime.getRuntime().exec(cmd);
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

        return reader.readLine();
    }

    private boolean healthCheck(String instance) {
        try {
            String[] parts = instance.split(":");
            Socket socket = new Socket(parts[0], Integer.parseInt(parts[1]));
            socket.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}