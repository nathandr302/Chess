package service;

import dataaccess.*;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import model.*;

public class Service {

    private final UserDAO users;
    private final GameDAO games;
    private final AuthDAO auths;

    public Service() throws DataAccessException {

        this.users = new SQLUserDAO();
        this.games = new SQLGameDAO();
        this.auths = new SQLAuthDAO();
    }


    public void clear() throws DataAccessException {
        users.clear();
        games.clear();
        auths.clear();
    }

    public AuthData registerUser(UserData user) throws DataAccessException, AlreadyTakenException, BadRequestException {
        users.createUser(user);
        return auths.createAuth(user.username());
    }

    public AuthData loginUser(LoginData user) throws BadRequestException, UnauthorizedException, DataAccessException {
        users.login(user);
        return auths.createAuth(user.username());

    }

    public void logoutUser(String auth) throws UnauthorizedException, DataAccessException, BadRequestException {
        auths.deleteAuth(auth);
    }

    public GamesListData listGames(String authToken) throws UnauthorizedException, DataAccessException, BadRequestException {
        auths.checkAuth(authToken);
        return games.list();
    }

    public int createGame(CreateGameData cGameData) throws BadRequestException, UnauthorizedException, DataAccessException {
        auths.checkAuth(cGameData.authToken());
        return games.create(cGameData);
    }

    public void joinGame(String authToken, JoinRequestData joinData) throws BadRequestException, UnauthorizedException, AlreadyTakenException, DataAccessException {
        auths.checkAuth(authToken);
        String username = auths.getUserFromAuthToken(authToken);
        games.join(username, joinData);
    }

    public GameData getGame(int gameID) throws UnauthorizedException, BadRequestException, DataAccessException {
        var gameList = games.list();
        for (var game : gameList.games()) {
            if (game.gameID() == gameID) {
                return game;
            }
        }
        return null;
    }

    public void updateGame(GameData gameData) throws DataAccessException {
        games.updateGame(gameData);
    }

    public String getUser(String authToken) throws BadRequestException {
        return auths.getUserFromAuthToken(authToken);
    }
}
