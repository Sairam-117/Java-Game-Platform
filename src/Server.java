import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;

public class Server {

    private static final int PORT = 12345;
    private List<ClientHandler> clients = new ArrayList<>();

    // --- Game Logic ---
    private Game game;
    private char currentPlayerMark;
    private boolean isAiGame = false; // Flag for 1-player or 2-player game

    // --- New Features ---
    private int playerXScore = 0;
    private int playerOScore = 0;
    private List<ClientHandler> replayVotes = new ArrayList<>();


    public static void main(String[] args) {
        new Server().startServer();
    }

    public void startServer() {
        System.out.println("Server started on port " + PORT + ". Waiting for players...");

        // Initialize the game
        game = new Game();
        currentPlayerMark = game.getCurrentPlayer(); // Should be 'X'

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            // --- Player 1 (Human) ---
            // Wait for the first player to connect
            Socket clientSocketX = serverSocket.accept();
            System.out.println("Player X connected: " + clientSocketX.getInetAddress());
            ClientHandler playerX = new ClientHandler(clientSocketX, this, 'X');
            clients.add(playerX);
            new Thread(playerX).start();
            playerX.sendMessage("WELCOME X");
            playerX.sendMessage("MESSAGE Waiting for opponent... (10 seconds)");

            // --- Player 2 (Human or AI) ---
            try {
                // Set a 10-second timeout to wait for a second player
                serverSocket.setSoTimeout(10000);

                // Wait for the second player
                Socket clientSocketO = serverSocket.accept();
                System.out.println("Player O connected: " + clientSocketO.getInetAddress());
                ClientHandler playerO = new ClientHandler(clientSocketO, this, 'O');
                clients.add(playerO);
                new Thread(playerO).start();
                playerO.sendMessage("WELCOME O");

                // --- 2-Player Game Start ---
                isAiGame = false;
                System.out.println("Both players connected. Starting 2-player game.");
                broadcast("MESSAGE Game start! Player X's turn.");
                broadcastBoardUpdate();

            } catch (SocketTimeoutException e) {
                // --- 1-Player AI Game Start ---
                isAiGame = true;
                System.out.println("One player connected. Starting AI game.");
                playerX.sendMessage("MESSAGE No opponent found. Starting game against AI.");
                playerX.sendMessage("MESSAGE Game start! Player X's turn.");
                broadcastBoardUpdate(); // Send board to Player X
            }

        } catch (IOException e) {
            System.err.println("Error in server: " + e.getMessage());
        }
    }

    /**
     * Sends a message to all connected clients.
     */
    public void broadcast(String message) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    /**
     * Sends the current board state to all clients.
     */
    public void broadcastBoardUpdate() {
        StringBuilder boardString = new StringBuilder();
        char[][] grid = game.getBoard().getGrid();
        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                boardString.append(grid[i][j] == ' ' ? '-' : grid[i][j]);
            }
        }
        broadcast("BOARD_UPDATE " + boardString.toString());
    }

    /**
     * Handles messages received from a client.
     */
    public synchronized void handleMessage(String message, ClientHandler sender) {
        System.out.println("Received message: " + message + " from Player " + sender.getPlayerMark());

        // New: Handle REPLAY command even if game is over
        if (message.startsWith("REPLAY") && game.isGameOver()) {
            handleReplayRequest(sender);
            return;
        }

        if (game.isGameOver()) {
            sender.sendMessage("MESSAGE Game is over. Send 'REPLAY' to play again.");
            return;
        }

        if (sender.getPlayerMark() != currentPlayerMark) {
            sender.sendMessage("MESSAGE It's not your turn.");
            return;
        }

        if (message.startsWith("MOVE")) {
            try {
                String[] parts = message.split(" ");
                int row = Integer.parseInt(parts[1]);
                int col = Integer.parseInt(parts[2]);

                if (game.makeMove(row, col)) {
                    // --- Human's move was successful ---
                    broadcastBoardUpdate();

                    if (game.isGameOver()) {
                        announceWinner();
                    } else {
                        // --- It's the next player's turn ---
                        currentPlayerMark = game.getCurrentPlayer(); // This is now 'O'

                        if (isAiGame) {
                            // --- AI's Turn ---
                            broadcast("MESSAGE Player O (AI) is thinking...");

                            // Call the Minimax "brain"
                            int[] aiMove = game.findBestMove();
                            game.makeMove(aiMove[0], aiMove[1]);

                            broadcastBoardUpdate();

                            if (game.isGameOver()) {
                                announceWinner();
                            } else {
                                // Switch back to Player X
                                currentPlayerMark = game.getCurrentPlayer();
                                broadcast("MESSAGE Player " + currentPlayerMark + "'s turn.");
                            }
                        } else {
                            // --- 2-Player Game: Next human's turn ---
                            broadcast("MESSAGE Player " + currentPlayerMark + "'s turn.");
                        }
                    }
                } else {
                    sender.sendMessage("MESSAGE Invalid move. Try again.");
                }
            } catch (Exception e) {
                sender.sendMessage("MESSAGE Invalid command format. Use: MOVE row col");
            }
        }
    }

    /**
     * Helper method to announce the winner or a draw.
     */
    private void announceWinner() {
        if (game.getWinner() == 'X') {
            playerXScore++;
            broadcast("MESSAGE --- Game Over! Player X wins! ---");
        } else if (game.getWinner() == 'O') {
            playerOScore++;
            broadcast("MESSAGE --- Game Over! Player O wins! ---");
        } else if (game.isDraw()) {
            broadcast("MESSAGE --- Game Over! It's a draw! ---");
        }

        // Announce score and ask for replay
        broadcast("MESSAGE Score: X - " + playerXScore + ", O - " + playerOScore);
        broadcast("MESSAGE Play again? Send 'REPLAY' to accept.");
    }

    /**
     * New: Handles a 'REPLAY' request from a client.
     */
    private void handleReplayRequest(ClientHandler sender) {
        if (!replayVotes.contains(sender)) {
            replayVotes.add(sender);
            sender.sendMessage("MESSAGE You have voted to play again. Waiting for opponent...");
        }

        int requiredVotes = isAiGame ? 1 : 2; // AI always "agrees"

        if (replayVotes.size() == requiredVotes) {
            // Both players (or 1 + AI) agree!
            broadcast("MESSAGE --- Starting new game! ---");
            replayVotes.clear();
            game.reset(); // Reset the game logic
            currentPlayerMark = game.getCurrentPlayer();
            broadcastBoardUpdate();
            broadcast("MESSAGE Player " + currentPlayerMark + "'s turn.");
        }
    }
}