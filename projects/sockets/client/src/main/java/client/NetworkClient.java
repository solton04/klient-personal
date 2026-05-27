package client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Handles all network communication with the Piškvorky server.
 */
public class NetworkClient {
    private static final Logger log = LoggerFactory.getLogger(NetworkClient.class);

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private Thread listenerThread;

    private Consumer<String> onMessageReceived;
    private Consumer<Exception> onConnectionLost;

    public NetworkClient(String host, int port) throws IOException {
        this.socket = new Socket(host, port);
        this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
    }

    /**
     * Sets the callback for when a message is received from the server.
     */
    public void setOnMessageReceived(Consumer<String> onMessageReceived) {
        this.onMessageReceived = onMessageReceived;
    }

    /**
     * Sets the callback for when the connection is lost.
     */
    public void setOnConnectionLost(Consumer<Exception> onConnectionLost) {
        this.onConnectionLost = onConnectionLost;
    }

    /**
     * Starts listening for messages in a background thread.
     */
    public void startListening() {
        listenerThread = new Thread(() -> {
            try {
                while (!socket.isClosed()) {
                    String message = reader.readLine();
                    if (message == null) {
                        break;
                    }
                    if (onMessageReceived != null) {
                        onMessageReceived.accept(message);
                    }
                }
            } catch (IOException e) {
                if (!socket.isClosed() && onConnectionLost != null) {
                    onConnectionLost.accept(e);
                }
            } finally {
                close();
            }
        });
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public void sendUser(String username) {
        sendMessage("USER " + username);
    }

    public void sendJoin(String roomName) {
        sendMessage("JOIN " + roomName);
    }

    public void sendMove(int x, int y) {
        sendMessage("MOVE " + x + " " + y);
    }

    private void sendMessage(String message) {
        if (writer != null) {
            writer.println(message);
        }
    }

    /**
     * Closes the network connection and stops the listener.
     */
    public void close() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            log.error("Error closing connection", e);
        }
    }
}
