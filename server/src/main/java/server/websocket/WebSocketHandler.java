package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.*;
import org.eclipse.jetty.websocket.api.Session;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager connections;

    public WebSocketHandler(ConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) throws IOException {
        UserGameCommand action = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        switch (action.getCommandType()) {
            case CONNECT:
                connect(ctx.session);
                break;
            case MAKE_MOVE:
                makeMove(ctx.session);
                break;
            case LEAVE:
                leave((Connection) ctx.session);
                break;
            case RESIGN:
                resign(ctx.session);
                break;
            default: {
                throw new IllegalStateException("Unexpected value: " + action.getCommandType());
            }
        }
    }

    private void connect(Connection connection, String visitorName) throws IOException {
        connections.add(connection, visitorName);
        var message = String.format("%s joined Chess game.", visitorName);
        var notification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        connections.broadcastAll(connection, notification);
    }

    private void makeMove(Session session) {
        try {

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void leave(Connection connection) {
        String visitorName = connections.remove(connection);
        if (visitorName != null) {
            var message = String.format("%s left Chess game", visitorName);
            var notification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
            connections.broadcastAll(connection, notification);
        }
    }

    private void resign(Session session) {
        try {

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        leave(new SessionConnection(ctx.session));
    }
}