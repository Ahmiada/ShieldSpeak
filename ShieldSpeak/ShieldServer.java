package ShieldSpeak;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import java.io.IOException;
import java.net.Socket;

public class ShieldServer {
    private static final int DEFAULT_PORT = 8080;
    private static final String DEFAULT_PASSCODE = "AstonShield2026";

    private final SSLServerSocket serverSocket;
    private final String roomPasscode;

    public ShieldServer() throws IOException {
        this(DEFAULT_PORT, DEFAULT_PASSCODE);
    }

    public ShieldServer(int port) throws IOException {
        this(port, DEFAULT_PASSCODE);
    }

    public ShieldServer(int port, String roomPasscode) throws IOException {
        SSLServerSocketFactory ssf = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
        this.serverSocket = (SSLServerSocket) ssf.createServerSocket(port);
        this.roomPasscode = roomPasscode;
        System.out.println("Secure ShieldServer (TLS) started on port " + port);
    }

    public void start() {
        while (!serverSocket.isClosed()) {
            try {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New secure connection from " + clientSocket.getInetAddress());
                new Thread(new ShieldClientHandler(clientSocket, roomPasscode)).start();
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    System.err.println("Error accepting secure connection: " + e.getMessage());
                }
            }
        }
    }

    public void close() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
                System.out.println("ShieldServer closed.");
            }
        } catch (IOException e) {
            System.err.println("Error closing ShieldServer: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        String passcode = DEFAULT_PASSCODE;

        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        if (args.length > 1) {
            passcode = args[1];
        }

        try {
            ShieldServer server = new ShieldServer(port, passcode);
            server.start();
        } catch (Exception e) {
            System.err.println("Failed to start ShieldServer: " + e.getMessage());
        }
    }
}