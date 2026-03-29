package br.upe.siga.app.response;

import br.upe.siga.app.connection.Clients;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.HashMap;

public class IOService {

    public void handleClient(Socket socket) throws IOException {
        String ip = socket.getInetAddress().getHostAddress();

        BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        while (!socket.isClosed()) {

            String requestLine = reader.readLine();
            if (requestLine == null || requestLine.isEmpty()) {
                break;
            }

            System.out.println("Received: " + requestLine);

            Map<String, String> headers = readHeaders(reader);

            String[] parts = requestLine.split(" ");
            if (parts.length < 3) {
                safeResponse(socket, StatusCode.BAD_REQUEST, "{\"error\": \"Invalid request.\"}");
                break;
            }

            String method = parts[0];
            String route = parts[1];

            if (method.equals("GET") && route.equals("/")) {

                String getBody = toJson(Messages.getMessages());
                sendMessage(socket, StatusCode.OK, getBody);

                continue;
            }

            if (method.equals("POST") && route.equals("/message")) {

                if (!Clients.getClients().containsKey(ip)) {
                    safeResponse(socket, StatusCode.FORBIDDEN,
                            "{\"error\": \"Client not registered.\"}");
                    break;
                }

                String postBody = readBody(reader, headers);
                Messages.addMessage(ip, postBody);

                sendMessage(socket, StatusCode.OK, postBody);

                continue;
            }

            safeResponse(socket, StatusCode.NOT_FOUND,
                    "{\"error\": \"Resource not found.\"}");

            break;
        }
    }

    private String toJson(Map<String, String> messages){
        StringBuilder json = new StringBuilder("{");

        json.append("\"host\": \"Hello, client!\"");

        if (!messages.isEmpty()) {
            json.append(", ");
        }

        int count = 0;

        for (Map.Entry<String, String> entry : messages.entrySet()) {
            json.append("\"").append(entry.getKey()).append("\": \"")
                    .append(entry.getValue()).append("\"");

            if (++count < messages.size()) {
                json.append(", ");
            }
        }

        json.append("}");
        return json.toString();
    }

    private Map<String, String> readHeaders(BufferedReader reader) throws IOException {
        Map<String, String> headers = new HashMap<>();
        String line;

        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int colonIndex = line.indexOf(':');
            if (colonIndex != -1) {
                String key = line.substring(0, colonIndex).trim();
                String value = line.substring(colonIndex + 1).trim();
                headers.put(key, value);
            }
        }
        return headers;
    }

    private String readBody(BufferedReader reader, Map<String, String> headers) throws IOException {
        String contentLengthHeader = null;

        for (String key : headers.keySet()) {
            if (key.equalsIgnoreCase("Content-Length")) {
                contentLengthHeader = headers.get(key);
                break;
            }
        }

        if (contentLengthHeader == null) return "";

        int contentLength = Integer.parseInt(contentLengthHeader);
        if (contentLength <= 0) return "";

        char[] bodyChars = new char[contentLength];
        int totalRead = 0;

        while (totalRead < contentLength) {
            int read = reader.read(bodyChars, totalRead, contentLength - totalRead);
            if (read == -1) break;
            totalRead += read;
        }

        return new String(bodyChars, 0, totalRead);
    }

    private void sendMessage(Socket socket, StatusCode statusCode, String json) throws IOException {
        byte[] body = json.getBytes();

        String response =
                "HTTP/1.1 " + statusCode.getCode() + " " + statusCode.getMessage() + "\r\n" +
                        "Content-Type: application/json\r\n" +
                        "Content-Length: " + body.length + "\r\n" +
                        "Connection: close\r\n" +
                        "\r\n" +
                        json;

        String ip = socket.getInetAddress().getHostAddress();
        Clients.add(ip, socket);

        socket.getOutputStream().write(response.getBytes());
        socket.getOutputStream().flush();

    }

    public void safeResponse(Socket socket, StatusCode statusCode, String json) {
        try {
            sendMessage(socket, statusCode, json);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}