package websocket.messages;

import chess.ChessGame;
import model.GameData;

public class LoadGameMessage extends ServerMessage {
    private final GameData game;

    public LoadGameMessage(ServerMessageType type, GameData game) {
        super(type);
        this.game = game;
    }

    public ChessGame getGameData() {
        return game.game();
    }

    public int getGameID() {
        return game.gameID();
    }
}
