package server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Server
{
    private static final Logger log = LoggerFactory.getLogger(Server.class);

    public static final Set<Connection> CONNECTIONS = new HashSet<>();

    // Manage users and rooms
    private static final java.util.Map<String, Connection> USERS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, GameRoom> ROOMS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Attempts to add a user to the server.
     * @param username The requested username
     * @param connection The connection requesting the username
     * @return true if successful, false if the name is already taken
     */
    public static synchronized boolean addUser(String username, Connection connection) {
        if (USERS.containsKey(username)) {
            return false;
        }
        USERS.put(username, connection);
        return true;
    }

    /**
     * Removes a user from the server.
     * @param username The username to remove
     */
    public static synchronized void removeUser(String username) {
        USERS.remove(username);
    }

    /**
     * Handles a user joining a room. If the room doesn't exist, it is created.
     * @param connection The connection joining the room
     * @param roomName The name of the room
     */
    public static synchronized void joinRoom(Connection connection, String roomName) {
        GameRoom room = ROOMS.computeIfAbsent(roomName, k -> new GameRoom(roomName));
        if (room.addPlayer(connection)) {
            connection.setCurrentRoom(room);
            connection.sendMessage("OK JOIN " + roomName);
        } else {
            connection.sendMessage("ERR Room is full");
        }
    }

    public static void main(String[] args)
    {
        log.info("Server started.");

        try (ServerSocket serverSocket = new ServerSocket(8080)) {
            while (true) {
                Socket socket = serverSocket.accept();

                Connection connection = new Connection(socket);
                synchronized (CONNECTIONS) {
                    CONNECTIONS.add(connection);
                }

                Thread thread = new Thread(connection);
                thread.start();
            }
        } catch (IOException e) {
            log.error("Error occurred in network communication.", e);
        }

        log.info("Server terminated.");
    }
}
