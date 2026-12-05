package dataaccess;


import model.CreateGameData;
import model.GameData;
import model.GamesListData;
import model.JoinRequestData;

public interface GameDAO {

    GamesListData list() throws BadRequestException, UnauthorizedException, DataAccessException;

    int create(CreateGameData cGameData) throws BadRequestException, UnauthorizedException, DataAccessException;

    void join(String username, JoinRequestData joinData) throws BadRequestException, AlreadyTakenException, DataAccessException;

    // SQLGameDAO.java (adjust table/column names to match your schema)
    void updateGame(GameData gameData) throws DataAccessException;

    void clear() throws DataAccessException;
}
