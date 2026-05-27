package server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Connection implements Runnable
{
    private static final Logger log = LoggerFactory.getLogger(Connection.class);

    private final Socket socket;

    private BufferedReader br;
    private PrintWriter pw;

    private String username;
    private GameRoom currentRoom;

    public Connection(Socket socket) {
        this.socket = socket;

        try {
            br = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            pw = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        } catch (IOException e) {
            try {
                socket.close();
            } catch (IOException ex) {
                log.error("Error occurred while initializing connection.", e);
            }
        }
    }

    public void sendMessage(String message) {
        synchronized (this) {
            pw.println(message);
        }
    }

    public String getUsername() {
        return username;
    }

    public void setCurrentRoom(GameRoom room) {
        this.currentRoom = room;
    }

    @Override
    public void run() {
        log.info("Handling connection: {}.", socket.toString());

        try {
            while (true) {
                String message = br.readLine();
                if (message == null) break;

                log.debug("Received: {}", message);
                processCommand(message);
            }
        } catch (IOException e) {
            log.error("Error occurred in network communication.", e);
        } finally {
            synchronized (Server.CONNECTIONS) {
                Server.CONNECTIONS.remove(this);
            }
            if (currentRoom != null) {
                currentRoom.removePlayer(this);
            }
            if (username != null) {
                Server.removeUser(username);
            }
            if (socket != null && !socket.isClosed()) {
                try {
                    socket.close();
                } catch (IOException ee) {
                    log.debug("Error occurred while closing socket.", ee);
                }
            }
        }

        log.info("Handling terminated: {}.", socket);
    }

    /**
     * Processes commands received from the client.
     * @param message The raw protocol message
     */
    private void processCommand(String message) {
        String[] parts = message.split(" ");
        String cmd = parts[0].toUpperCase();

        try {
            switch (cmd) {
                case "USER":
                    if (parts.length > 1) {
                        String requestedName = parts[1];
                        if (Server.addUser(requestedName, this)) {
                            this.username = requestedName;
                            sendMessage("OK");
                        } else {
                            sendMessage("ERR Name already taken");
                        }
                    } else {
                        sendMessage("ERR Invalid USER command");
                    }
                    break;

                case "JOIN":
                    if (username == null) {
                        sendMessage("ERR Not logged in");
                        return;
                    }
                    if (parts.length > 1) {
                        String roomName = parts[1];
                        Server.joinRoom(this, roomName);
                    } else {
                        sendMessage("ERR Invalid JOIN command");
                    }
                    break;

                case "MOVE":
                    if (currentRoom == null) {
                        sendMessage("ERR Not in a room");
                        return;
                    }
                    if (parts.length > 2) {
                        int x = Integer.parseInt(parts[1]);
                        int y = Integer.parseInt(parts[2]);
                        if (currentRoom.playMove(this, x, y)) {
                            sendMessage("OK");
                        } else {
                            sendMessage("ERR Invalid move");
                        }
                    } else {
                        sendMessage("ERR Invalid MOVE command");
                    }
                    break;

                case "PING":
                    sendMessage("PONG");
                    break;

                default:
                    sendMessage("ERR Unknown command");
            }
        } catch (Exception e) {
            log.error("Error parsing command: " + message, e);
            sendMessage("ERR Processing error");
        }
    }
}
