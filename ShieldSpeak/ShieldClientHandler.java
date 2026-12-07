package ShieldSpeak;

import java.io.*;
import java.net.Socket;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class ShieldClientHandler implements Runnable {
    public static final Set<ShieldClientHandler> connectedClients =
            Collections.synchronizedSet(new HashSet<>());

    private final Socket clientSocket;
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;
    private String clientUsername;
    private boolean registered = false;

    public ShieldClientHandler(Socket socket, String expectedPasscode) {
        this.clientSocket = socket;
        try {
            this.bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));

            String name = bufferedReader.readLine();
            String suppliedPasscode = bufferedReader.readLine();

            if (suppliedPasscode == null || !suppliedPasscode.equals(expectedPasscode)) {
                sendLine(bufferedWriter, "AUTH_FAILED: Invalid room passcode.");
                closeEverything();
                return;
            }

            if (name == null || name.isBlank()) {
                name = "Anonymous";
            }
            this.clientUsername = name.trim();

            connectedClients.add(this);
            registered = true;
            sendLine(bufferedWriter, "AUTH_OK: Welcome to ShieldSpeak!");
            broadcastMessage("SERVER: " + clientUsername + " has joined the chat!");
        } catch (IOException e) {
            closeEverything();
        }
    }

    @Override
    public void run() {
        if (!registered) {
            return;
        }

        String messageFromClient;
        while (clientSocket != null && !clientSocket.isClosed()) {
            try {
                messageFromClient = bufferedReader.readLine();
                if (messageFromClient == null || messageFromClient.equalsIgnoreCase("/exit")) {
                    break;
                }
                if (!messageFromClient.isBlank()) {
                    broadcastMessage(clientUsername + ": " + messageFromClient);
                }
            } catch (IOException e) {
                break;
            }
        }
        closeEverything();
    }

    private void sendLine(BufferedWriter writer, String line) throws IOException {
        writer.write(line);
        writer.newLine();
        writer.flush();
    }

    public void broadcastMessage(String messageToSend) {
        synchronized (connectedClients) {
            for (ShieldClientHandler clientHandler : connectedClients) {
                try {
                    sendLine(clientHandler.bufferedWriter, messageToSend);
                } catch (IOException e) {
                    clientHandler.closeEverything();
                }
            }
        }
    }

    public void closeEverything() {
        if (registered && connectedClients.remove(this)) {
            registered = false;
            broadcastMessage("SERVER: " + clientUsername + " has left the chat!");
        }
        try {
            if (bufferedReader != null) bufferedReader.close();
            if (bufferedWriter != null) bufferedWriter.close();
            if (clientSocket != null && !clientSocket.isClosed()) clientSocket.close();
        } catch (IOException e) {
            System.err.println("Error closing client resources: " + e.getMessage());
        }
    }
}