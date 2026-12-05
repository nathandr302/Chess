package server.websocket;

import com.google.gson.Gson;
import dataaccess.BadRequestException;
import io.javalin.websocket.*;
import org.eclipse.jetty.websocket.api.Session;
import service.Service;
import websocket.commands.UserGameCommand;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager connections;
    private final Service service;

    public WebSocketHandler(ConnectionManager connections, Service service) {
        this.connections = connections;
        this.service = service;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) throws IOException, BadRequestException {
        UserGameCommand action = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        var connection = new SessionConnection(ctx.session);
        switch (action.getCommandType()) {
            case CONNECT:
                connect(connection, action);
                break;
            case MAKE_MOVE:
                makeMove(ctx.session);
                break;
            case LEAVE:
                leave(connection, action.getAuthToken());
                break;
            case RESIGN:
                resign(ctx.session);
                break;
            default: {
                throw new IllegalStateException("Unexpected value: " + action.getCommandType());
            }
        }
    }

    private void connect(Connection connection, UserGameCommand action) throws IOException, BadRequestException {
        connections.add(connection, action.getAuthToken());

        var message = String.format("%s joined Chess game.", service.getUser(action.getAuthToken()));
        var notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        connections.broadcastAll(connection, notification);
    }

    private void makeMove(Session session) {
        try {

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void leave(Connection connection, String authToken) {
        String visitorName = connections.remove(connection);
        if (visitorName != null) {
            var message = String.format("%s left Chess game", visitorName);
            var notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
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
    }
}