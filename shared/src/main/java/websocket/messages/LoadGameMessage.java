package websocket.messages;

import model.GameData;

public class LoadGameMessage extends ServerMessage {
    private final GameData gameData;

    public LoadGameMessage(ServerMessageType type, GameData game) {
        super(type);
        this.gameData = game;
    }


    public GameData getGameData() {
        return gameData;
    }

    public int getGameID() {
        return gameData.gameID();
    }
}
