package ShieldSpeak;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.util.Scanner;

public class ShieldClient {
    private final SSLSocket socket;
    private final BufferedReader bufferedReader;
    private final BufferedWriter bufferedWriter;

    public ShieldClient(SSLSocket socket, BufferedReader reader, BufferedWriter writer) {
        this.socket = socket;
        this.bufferedReader = reader;
        this.bufferedWriter = writer;
    }

    public void listenForMessages() {
        new Thread(() -> {
            String messageFromServer;
            try {
                while (!socket.isClosed() && (messageFromServer = bufferedReader.readLine()) != null) {
                    System.out.println(messageFromServer);
                }
            } catch (IOException e) {
                if (!socket.isClosed()) {
                    System.out.println("Disconnected from server.");
                }
            } finally {
                closeEverything();
            }
        }).start();
    }

    public void sendMessageLoop(Scanner scanner) {
        try {
            while (!socket.isClosed() && scanner.hasNextLine()) {
                String messageToSend = scanner.nextLine();
                bufferedWriter.write(messageToSend);
                bufferedWriter.newLine();
                bufferedWriter.flush();

                if (messageToSend.equalsIgnoreCase("/exit")) {
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("Error sending message: " + e.getMessage());
        } finally {
            closeEverything();
        }
    }

    public void closeEverything() {
        try {
            if (bufferedReader != null) bufferedReader.close();
            if (bufferedWriter != null) bufferedWriter.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing client: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;

        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your username: ");
        String username = scanner.nextLine();
        System.out.print("Enter room passcode: ");
        String passcode = scanner.nextLine();

        try {
            SSLSocketFactory sf = (SSLSocketFactory) SSLSocketFactory.getDefault();
            SSLSocket socket = (SSLSocket) sf.createSocket(host, port);
            socket.startHandshake();

            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            writer.write(username);
            writer.newLine();
            writer.write(passcode);
            writer.newLine();
            writer.flush();

            String authResponse = reader.readLine();
            System.out.println(authResponse);
            if (authResponse == null || !authResponse.startsWith("AUTH_OK")) {
                socket.close();
                return;
            }

            ShieldClient client = new ShieldClient(socket, reader, writer);
            client.listenForMessages();
            client.sendMessageLoop(scanner);
        } catch (IOException e) {
            System.err.println("Unable to connect securely to server: " + e.getMessage());
        }
    }
}