/**
 * This interface is a "contract" for all games on our platform.
 * Any game we create (TicTacToe, RPS, etc.) must implement these methods.
 */
public interface GameInterface {

    /**
     * Called when the game session starts.
     * The game should send its welcome messages.
     */
    void startGame();

    /**
     * Called by the GameSession when it receives a move from a player.
     * @param player The ClientHandler who sent the move.
     * @param message The raw move command (e.g., "1 2" or "R").
     */
    void handleMove(ClientHandler player, String message);

    /**
     * Called when a player sends the "REPLAY" command for a rematch.
     * @param player The ClientHandler who wants a rematch.
     */
    void handleReplayRequest(ClientHandler player);

    /**
     * Called when a player sends the "EXIT" command to quit.
     * @param player The ClientHandler who wants to exit.
     */
    void handleExitRequest(ClientHandler player);

    /**
     * Called when a player disconnects mid-game.
     * @param forfeiter The ClientHandler who disconnected.
     */
    void forfeit(ClientHandler forfeiter);
}