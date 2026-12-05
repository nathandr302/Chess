package server.websocket;

import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private final Map<Integer, Set<Connection>> gameConnections = new ConcurrentHashMap<>();

    public void add(int gameID, Connection connection) {
        gameConnections.computeIfAbsent(gameID, k -> ConcurrentHashMap.newKeySet()).add(connection);
    }

    public void remove(int gameID, Connection connection) {
        Set<Connection> connections = gameConnections.get(gameID);
        if (connections != null) {
            connections.remove(connection);
            if (connections.isEmpty()) {
                gameConnections.remove(gameID);
            }
        }
    }

    public void removeFromAll(Connection connection) {
        for (Set<Connection> connections : gameConnections.values()) {
            connections.remove(connection);
        }
    }

    public void sendToOne(Connection connection, ServerMessage message) throws IOException {
        if (connection.isOpen()) {
            connection.send(message.toJson()); // or new Gson().toJson(message)
        }
    }

    public void broadcast(int gameID, Connection exclude, ServerMessage message) {
        Set<Connection> connections = gameConnections.get(gameID);
        if (connections == null) {
            return;
        }
        String json = message.toJson(); // or new Gson().toJson(message)
        for (Connection conn : connections) {
            if (conn.equals(exclude)) {
                continue;
            }
            if (!conn.isOpen()) {
                connections.remove(conn);
                continue;
            }
            try {
                conn.send(json);
            } catch (IOException ex) {
                connections.remove(conn);
            }
        }
    }
}
