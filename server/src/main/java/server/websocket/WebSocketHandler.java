package server.websocket;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import io.javalin.websocket.*;
import model.GameData;
import service.Service;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private static final Gson GSON = new Gson();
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
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        connections.removeFromAll(new SessionConnection(ctx.session));
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        var connection = new SessionConnection(ctx.session);
        try {
            UserGameCommand command = GSON.fromJson(ctx.message(), UserGameCommand.class);
            switch (command.getCommandType()) {
                case CONNECT -> connect(connection, command);
                case MAKE_MOVE -> {
                    MakeMoveCommand moveCmd = GSON.fromJson(ctx.message(), MakeMoveCommand.class);
                    makeMove(connection, moveCmd);
                }
                case LEAVE -> leave(connection, command);
                case RESIGN -> resign(connection, command);
            }
        } catch (Exception ex) {
            sendError(connection, "Error: " + ex.getMessage());
        }
    }

    private void connect(Connection connection, UserGameCommand command) throws Exception {
        String username = validateAuth(command.getAuthToken());
        GameData gameData = validateGame(command.getGameID());

        connections.add(command.getGameID(), connection);
        connections.sendToOne(connection, new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData));

        String role = getRoleDescription(username, gameData);
        var notification = new NotificationMessage(
                String.format("%s joined the game as %s", username, role)
        );
        connections.broadcast(command.getGameID(), connection, notification);
    }

    private void makeMove(Connection connection, MakeMoveCommand command) throws Exception {
        String username = validateAuth(command.getAuthToken());
        GameData gameData = validateGame(command.getGameID());
        ChessGame game = gameData.game();

        if (game.isGameOver()) {
            sendError(connection, "Error: game is already over");
            return;
        }

        ChessGame.TeamColor playerColor = getPlayerColor(username, gameData);
        if (playerColor == null) {
            sendError(connection, "Error: observers cannot make moves");
            return;
        }
        if (game.getTeamTurn() != playerColor) {
            sendError(connection, "Error: it is not your turn");
            return;
        }

        ChessMove move = command.getMove();
        try {
            game.makeMove(move);
        } catch (InvalidMoveException ex) {
            sendError(connection, "Error: invalid move");
            return;
        }

        ChessGame.TeamColor opponentColor = (playerColor == ChessGame.TeamColor.WHITE)
                ? ChessGame.TeamColor.BLACK
                : ChessGame.TeamColor.WHITE;
        String opponentName = (opponentColor == ChessGame.TeamColor.WHITE)
                ? gameData.whiteUsername()
                : gameData.blackUsername();

        String statusMessage = null;
        if (game.isInCheckmate(opponentColor)) {
            game.setGameOver(true);
            statusMessage = String.format("%s is in checkmate. %s wins!", opponentName, username);
        } else if (game.isInStalemate(opponentColor)) {
            game.setGameOver(true);
            statusMessage = String.format("%s is in stalemate. The game is a draw.", opponentName);
        } else if (game.isInCheck(opponentColor)) {
            statusMessage = String.format("%s is in check.", opponentName);
        }

        service.updateGame(gameData);

        // 1. Send updated board to everyone (including root)
        connections.broadcast(command.getGameID(), null, new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData));

        // 2. Notify everyone EXCEPT root about the move
        var moveNotice = new NotificationMessage(
                String.format("%s moved %s", username, move)
        );
        connections.broadcast(command.getGameID(), connection, moveNotice);

        // 3. Notify EVERYONE if check, checkmate, or stalemate occurred
        if (statusMessage != null) {
            var statusNotice = new NotificationMessage(

                    statusMessage
            );
            connections.broadcast(command.getGameID(), null, statusNotice);
        }
    }

    private void leave(Connection connection, UserGameCommand command) throws Exception {
        String username = validateAuth(command.getAuthToken());
        GameData gameData = validateGame(command.getGameID());

        // Clear player seat in DB if a player (not observer) is leaving
        if (username.equals(gameData.whiteUsername())) {
            service.updateGame(new GameData(
                    gameData.gameID(), null, gameData.blackUsername(), gameData.gameName(), gameData.game()));
        } else if (username.equals(gameData.blackUsername())) {
            service.updateGame(new GameData(
                    gameData.gameID(), gameData.whiteUsername(), null, gameData.gameName(), gameData.game()));
        }

        connections.remove(command.getGameID(), connection);

        var notification = new NotificationMessage(
                String.format("%s left the game", username)
        );
        connections.broadcast(command.getGameID(), connection, notification);
    }

    private void resign(Connection connection, UserGameCommand command) throws Exception {
        String username = validateAuth(command.getAuthToken());
        GameData gameData = validateGame(command.getGameID());
        ChessGame game = gameData.game();

        if (getPlayerColor(username, gameData) == null) {
            sendError(connection, "Error: observers cannot resign");
            return;
        }
        if (game.isGameOver()) {
            sendError(connection, "Error: game is already over");
            return;
        }

        game.setGameOver(true);
        service.updateGame(gameData);

        // Notify EVERYONE (including root) — do NOT remove them from connections
        var notification = new NotificationMessage(
                String.format("%s resigned. Game over.", username)
        );
        connections.broadcast(command.getGameID(), null, notification);
    }

    // --- Helpers ---

    private String validateAuth(String authToken) throws Exception {
        String username = service.getUser(authToken);
        if (username == null) {
            throw new IllegalArgumentException("unauthorized");
        }
        return username;
    }

    private GameData validateGame(int gameID) throws Exception {
        GameData gameData = service.getGame(gameID);
        if (gameData == null) {
            throw new IllegalArgumentException("game not found");
        }
        return gameData;
    }

    private ChessGame.TeamColor getPlayerColor(String username, GameData gameData) {
        if (username.equals(gameData.whiteUsername())) {
            return ChessGame.TeamColor.WHITE;
        }
        if (username.equals(gameData.blackUsername())) {
            return ChessGame.TeamColor.BLACK;
        }
        return null;
    }

    private String getRoleDescription(String username, GameData gameData) {
        ChessGame.TeamColor color = getPlayerColor(username, gameData);
        return (color != null) ? color.name() : "an observer";
    }

    private void sendError(Connection connection, String errorText) {
        try {
            connections.sendToOne(connection, new ErrorMessage(errorText));
        } catch (IOException ignored) {
        }
    }
}