package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.*;
import org.eclipse.jetty.websocket.api.Session;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private ConnectionManager connections = new ConnectionManager();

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
            case CONNECT -> connect(ctx.session);
            case MAKE_MOVE -> makeMove(ctx.session);
            case LEAVE -> leave(ctx.session);
            case RESIGN -> resign(ctx.session);
            default -> throw new IllegalStateException("Unexpected value: " + action.getCommandType());
        }
    }

    private void connect(Session session) throws IOException {
        connections.add(session,);
        var message = "";
        var notification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION);
        connections.broadcast(session, notification);
    }

    private void makeMove(Session session) {
        try {

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void leave(Session session) throws IOException {
        var message = "";
        var notification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION);
        connections.broadcast(session, notification);
        connections.remove(session);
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