import java.util.ArrayList;
import java.util.List;

/**
 * TicTacToe game module.
 * Now supports both 2-player and 1-player (AI) modes.
 */
public class TicTacToeGame implements GameInterface {

    private GameSession session;
    private Board board;
    private char currentPlayer;
    private char winner;
    private boolean isAiGame;

    private int playerXScore = 0;
    private int playerOScore = 0;
    private List<ClientHandler> replayVotes = new ArrayList<>();

    public TicTacToeGame(GameSession session, boolean isAiGame) {
        this.session = session;
        this.isAiGame = isAiGame;
        this.board = new Board();
    }

    @Override
    public void startGame() {
        this.currentPlayer = 'X';
        this.winner = ' ';
        this.board.reset();

        if (isAiGame) {
            session.broadcast("MESSAGE --- Game vs. AI Start! ---");
            session.broadcast("MESSAGE You are Player X. The AI is Player O.");
        } else {
            session.broadcast("MESSAGE --- Game Start! ---");
            session.broadcast("MESSAGE " + session.getPlayerX().getPlayerName() + " is Player X.");
            session.broadcast("MESSAGE " + session.getPlayerO().getPlayerName() + " is Player O.");
        }

        session.broadcast("MESSAGE Player X's turn.");
        session.broadcast("MESSAGE Use 'MOVE row col' (e.g., 'MOVE 1 1')");
        broadcastBoardUpdate();
    }

    @Override
    public synchronized void handleMove(ClientHandler player, String message) {
        if (winner != ' ' || board.isFull()) {
            player.sendMessage("MESSAGE Game is over. Send 'REPLAY' for rematch or 'EXIT' to quit.");
            return;
        }
        if (player.getPlayerMark() != currentPlayer) {
            player.sendMessage("MESSAGE It's not your turn.");
            return;
        }

        // This method now expects the message to be "row col"
        // The "MOVE" part was handled by the Server
        try {
            String[] parts = message.trim().split("\\s+"); // Use the robust splitter

            if (parts.length != 2) {
                player.sendMessage("MESSAGE Invalid format. Use: 'MOVE row col' (e.g., 'MOVE 1 1')");
                return;
            }

            int row = Integer.parseInt(parts[0]);
            int col = Integer.parseInt(parts[1]);

            if (makeMove(row, col)) {
                // --- Human's move was successful ---
                broadcastBoardUpdate();
                if (isGameOver()) {
                    announceWinner();
                    return; // Game is over, stop here
                }

                // --- Switch to next player ---
                currentPlayer = (currentPlayer == 'X') ? 'O' : 'X';

                // --- If AI game, make AI move ---
                if (isAiGame) {
                    session.broadcast("MESSAGE AI (Player O) is thinking...");

                    // Call the Minimax "brain"
                    int[] aiMove = findBestMove();
                    makeMove(aiMove[0], aiMove[1]);

                    broadcastBoardUpdate();

                    if (isGameOver()) {
                        announceWinner();
                    } else {
                        // Switch back to Player X
                        currentPlayer = (currentPlayer == 'X') ? 'O' : 'X';
                        session.broadcast("MESSAGE Player X's turn.");
                    }
                } else {
                    // --- 2-Player Game: Next human's turn ---
                    session.broadcast("MESSAGE Player " + currentPlayer + "'s turn.");
                }
            } else {
                player.sendMessage("MESSAGE Invalid move. That space is taken or out of bounds.");
            }
        } catch (Exception e) {
            // This will catch if the user types "MOVE A B"
            player.sendMessage("MESSAGE Invalid format. Use: 'MOVE row col' (e.g., 'MOVE 1 1')");
        }
    }

    @Override
    public synchronized void handleReplayRequest(ClientHandler player) {
        if (!isGameOver()) {
            player.sendMessage("MESSAGE The game is not over yet!");
            return;
        }

        if (!replayVotes.contains(player)) {
            replayVotes.add(player); // Add the human's vote
        }

        if (isAiGame) {
            // AI always accepts a rematch
            session.broadcast("MESSAGE AI accepts! Starting new game...");
            replayVotes.clear();
            startGame();
        } else {
            // 2-Player game
            player.sendMessage("MESSAGE You voted for a rematch. Waiting for opponent...");
            session.getOpponent(player).sendMessage("MESSAGE Your opponent wants a rematch! Send 'REPLAY'.");

            if (replayVotes.size() == 2) {
                session.broadcast("MESSAGE --- Starting new game! ---");
                replayVotes.clear();
                startGame();
            }
        }
    }

    @Override
    public synchronized void handleExitRequest(ClientHandler player) {
        session.broadcast("MESSAGE " + player.getPlayerName() + " has voted to exit. Returning to lobby.");
        session.endGameAndReturnToLobby();
    }

    @Override
    public synchronized void forfeit(ClientHandler forfeiter) {
        if (isGameOver()) {
            session.endGameAndReturnToLobby();
            return;
        }

        String winnerName = isAiGame ? "AI" : session.getOpponent(forfeiter).getPlayerName();
        session.broadcast("MESSAGE " + forfeiter.getPlayerName() + " disconnected. Player " + winnerName + " wins!");

        session.endGameAndReturnToLobby();
    }

    private void broadcastBoardUpdate() {
        StringBuilder boardString = new StringBuilder();
        char[][] grid = board.getGrid();
        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                boardString.append(grid[i][j] == ' ' ? '-' : grid[i][j]);
            }
        }
        session.broadcast("BOARD_UPDATE " + boardString.toString());
    }

    private void announceWinner() {
        String winnerName;
        if (winner == 'X') {
            playerXScore++;
            winnerName = session.getPlayerX().getPlayerName();
        } else if (winner == 'O') {
            playerOScore++;
            winnerName = isAiGame ? "AI" : session.getPlayerO().getPlayerName();
        } else {
            winnerName = "No one";
        }

        if (isDraw()) {
            session.broadcast("MESSAGE --- Game Over! It's a draw! ---");
        } else {
            session.broadcast("MESSAGE --- Game Over! Player " + winner + " (" + winnerName + ") wins! ---");
        }

        String scoreMessage = "Score: " + session.getPlayerX().getPlayerName() + " (X) - " + playerXScore +
                " | " + (isAiGame ? "AI" : session.getPlayerO().getPlayerName()) + " (O) - " + playerOScore;
        session.broadcast("MESSAGE " + scoreMessage);
    }

    // --- Internal Game Logic Methods ---

    private boolean makeMove(int row, int col) {
        if (row < 0 || row >= Board.SIZE || col < 0 || col >= Board.SIZE || !board.isCellEmpty(row, col)) {
            return false;
        }
        board.placeMove(row, col, currentPlayer);
        if (checkWinner()) {
            winner = currentPlayer;
        }
        return true;
    }

    private boolean checkWinner() {
        char[][] grid = board.getGrid();
        for (int i = 0; i < Board.SIZE; i++) {
            if (grid[i][0] != ' ' && grid[i][0] == grid[i][1] && grid[i][1] == grid[i][2]) return true;
            if (grid[0][i] != ' ' && grid[0][i] == grid[1][i] && grid[1][i] == grid[2][i]) return true;
        }
        if (grid[0][0] != ' ' && grid[0][0] == grid[1][1] && grid[1][1] == grid[2][2]) return true;
        if (grid[0][2] != ' ' && grid[0][2] == grid[1][1] && grid[1][1] == grid[2][0]) return true;
        return false;
    }

    private boolean isDraw() {
        return board.isFull() && winner == ' ';
    }

    private boolean isGameOver() {
        return winner != ' ' || board.isFull();
    }

    // --- AI MINIMAX LOGIC ---

    public int[] findBestMove() {
        int bestScore = Integer.MIN_VALUE;
        int[] bestMove = {-1, -1};
        char[][] grid = board.getGrid();

        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                if (grid[i][j] == ' ') {
                    grid[i][j] = 'O'; // AI is 'O'
                    int score = minimax(grid, 0, false);
                    grid[i][j] = ' ';
                    if (score > bestScore) {
                        bestScore = score;
                        bestMove[0] = i;
                        bestMove[1] = j;
                    }
                }
            }
        }
        return bestMove;
    }

    private int minimax(char[][] grid, int depth, boolean isMaximizing) {
        int score = evaluateBoard(grid);

        if (score == 10) return score - depth;
        if (score == -10) return score + depth;
        if (isBoardFull(grid)) return 0;

        if (isMaximizing) { // AI's turn (O)
            int best = Integer.MIN_VALUE;
            for (int i = 0; i < Board.SIZE; i++) {
                for (int j = 0; j < Board.SIZE; j++) {
                    if (grid[i][j] == ' ') {
                        grid[i][j] = 'O';
                        best = Math.max(best, minimax(grid, depth + 1, false));
                        grid[i][j] = ' ';
                    }
                }
            }
            return best;
        } else { // Human's turn (X)
            int best = Integer.MAX_VALUE;
            for (int i = 0; i < Board.SIZE; i++) {
                for (int j = 0; j < Board.SIZE; j++) {
                    if (grid[i][j] == ' ') {
                        grid[i][j] = 'X';
                        best = Math.min(best, minimax(grid, depth + 1, true));
                        grid[i][j] = ' ';
                    }
                }
            }
            return best;
        }
    }

    private int evaluateBoard(char[][] grid) {
        for (int i = 0; i < Board.SIZE; i++) {
            if (grid[i][0] != ' ' && grid[i][0] == grid[i][1] && grid[i][1] == grid[i][2]) {
                return (grid[i][0] == 'O') ? 10 : -10;
            }
            if (grid[0][i] != ' ' && grid[0][i] == grid[1][i] && grid[1][i] == grid[2][i]) {
                return (grid[0][i] == 'O') ? 10 : -10;
            }
        }
        if (grid[0][0] != ' ' && grid[0][0] == grid[1][1] && grid[1][1] == grid[2][2]) {
            return (grid[0][0] == 'O') ? 10 : -10;
        }
        if (grid[0][2] != ' ' && grid[0][2] == grid[1][1] && grid[1][1] == grid[2][0]) {
            return (grid[0][2] == 'O') ? 10 : -10;
        }
        return 0; // No winner
    }

    private boolean isBoardFull(char[][] grid) {
        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                if (grid[i][j] == ' ') return false;
            }
        }
        return true;
    }
}