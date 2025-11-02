/**
 * This class is the "Game Runner." It manages one single game instance.
 * It is now upgraded to support both 2-player and 1-player (AI) games.
 */
public class GameSession {
    private Server server;
    private ClientHandler playerX; // Always the human
    private ClientHandler playerO; // The human opponent, or NULL if AI
    private boolean isAiGame;
    private GameInterface game; // The actual game logic (TTT, RPS, etc.)

    /**
     * Constructor for 2-Player games
     */
    public GameSession(Server server, ClientHandler playerX, ClientHandler playerO, String gameName) {
        this.server = server;
        this.playerX = playerX;
        this.playerO = playerO;
        this.isAiGame = false;
        this.game = createGameModule(gameName);
    }

    /**
     * Constructor for 1-Player AI games
     */
    public GameSession(Server server, ClientHandler player, String gameName) {
        this.server = server;
        this.playerX = player;
        this.playerO = null; // No second human
        this.isAiGame = true;
        this.game = createGameModule(gameName);
    }

    /**
     * This is the "Factory" part
     * It creates the correct game object based on the string name.
     */
    private GameInterface createGameModule(String gameName) {
        switch(gameName) {
            case "TICTACTOE":
                return new TicTacToeGame(this, isAiGame);
            case "RPS":
                return new RPSGame(this, isAiGame);

            // --- THIS IS THE FIX ---
            case "QUIZ":
                // Quiz doesn't support AI, but we check for that in Server.java
                return new QuizGame(this);
            // --- END FIX ---

            default:
                // Default to TTT if something goes wrong
                return new TicTacToeGame(this, isAiGame);
        }
    }

    public void startGame() {
        // Set the game state in the client handlers
        playerX.setCurrentGame(this, 'X');
        if (!isAiGame) {
            playerO.setCurrentGame(this, 'O');
        }

        game.startGame();
    }

    /**
     * Sends a message to all human players in this game.
     */
    public void broadcast(String message) {
        playerX.sendMessage(message);
        if (!isAiGame) {
            playerO.sendMessage(message);
        }
    }

    /**
     * Called by the Server when a game ends.
     */
    public void endGameAndReturnToLobby() {
        server.endGame(this);
    }

    // --- Getters for the game modules to use ---
    public GameInterface getGame() { return game; }
    public ClientHandler getPlayerX() { return playerX; }
    public ClientHandler getPlayerO() { return playerO; }
    public boolean isAiGame() { return isAiGame; }

    public ClientHandler getOpponent(ClientHandler player) {
        if (isAiGame) return null; // No human opponent
        return (player == playerX) ? playerO : playerX;
    }
}